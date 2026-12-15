package vn.demo.shop;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api")
class ShopController {
 private final CustomerRepository customers;
 private final OrderRepository orders;
 private final RestTemplate http;
 private final String paymentUrl;
 private final String inventoryUrl;
 private final String shippingUrl;
 private final OrderEventPublisher events;
 ShopController(CustomerRepository customers, OrderRepository orders, OrderEventPublisher events, RestTemplateBuilder builder,
                @Value("${payment.service.url}") String paymentUrl,
                @Value("${inventory.service.url}") String inventoryUrl,
                @Value("${shipping.service.url}") String shippingUrl) {
  this.customers=customers; this.orders=orders; this.events=events; this.http=builder.build(); this.paymentUrl=paymentUrl; this.inventoryUrl=inventoryUrl; this.shippingUrl=shippingUrl;
 }

 @GetMapping("/products")
 public List<Product> products() {
  return catalog().stream().map(p -> new Product(p.id(),p.name(),p.description(),p.price(),p.imageUrl(),stock(p.id()).availableQuantity())).toList();
 }

 @Cacheable(value="products", key="'catalog'")
 public List<Product> catalog() {
  return List.of(
   new Product(1,"Tai nghe không dây","Âm thanh rõ, pin lâu, phù hợp nghe nhạc hằng ngày.",590000,"https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=900&q=80",0),
   new Product(2,"Bình giữ nhiệt","Bình thép không gỉ, dung tích 500ml.",220000,"https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=900&q=80",0),
   new Product(3,"Balo tối giản","Balo nhẹ, nhiều ngăn, phù hợp đi học và đi làm.",450000,"https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=900&q=80",0),
   new Product(4,"Đèn bàn LED","Đèn bàn ánh sáng dịu, điều chỉnh góc chiếu.",310000,"https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=900&q=80",0)
  );
 }
 @GetMapping("/products/{id}") public Product product(@PathVariable long id) {
  Product p=catalog().stream().filter(x->x.id()==id).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
  return new Product(p.id(),p.name(),p.description(),p.price(),p.imageUrl(),stock(id).availableQuantity());
 }

 @PostMapping("/orders") @ResponseStatus(HttpStatus.CREATED) @Transactional
 public OrderResponse create(@RequestBody OrderRequest request) {
  if (blank(request.customerName()) || blank(request.phone()) || blank(request.address()) || request.items()==null || request.items().isEmpty())
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Vui lòng nhập đủ thông tin khách hàng và sản phẩm");
  List<RequestedItem> reserved=new ArrayList<>();
  try {
   List<Map<String,Object>> lineItems=new ArrayList<>(); BigDecimal total=BigDecimal.ZERO;
   for (RequestedItem item:request.items()) {
    if(item.quantity()<1 || item.quantity()>99) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Số lượng không hợp lệ");
    Product p=catalog().stream().filter(x->x.id()==item.productId()).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy sản phẩm"));
    reserve(item); reserved.add(item);
    BigDecimal price=BigDecimal.valueOf(p.price());
    lineItems.add(Map.of("productId",p.id(),"productName",p.name(),"quantity",item.quantity(),"unitPrice",price));
    total=total.add(price.multiply(BigDecimal.valueOf(item.quantity())));
   }
   Customer customer=customers.findByPhone(request.phone().trim()).orElseGet(Customer::new);
   customer.setName(request.customerName().trim()); customer.setPhone(request.phone().trim()); customer.setAddress(request.address().trim());
   customer=customers.save(customer);
   OrderEntity order=new OrderEntity(); order.setCustomer(customer); order.setItemsJson(Json.write(lineItems)); order.setTotal(total); order.setPaymentStatus("PENDING"); order.setCreatedAt(Instant.now());
   order=orders.save(order);
   PaymentResult payment=http.postForObject(paymentUrl+"/api/payments",new PaymentRequest(order.getId(),total,"VND"),PaymentResult.class);
   order.setPaymentStatus(payment==null?"PENDING":payment.status()); orders.save(order);
   try { http.postForObject(shippingUrl+"/api/shipments", new ShipmentRequest(order.getId(), customer.getAddress()), Map.class); } catch (Exception ignored) { /* shipment can be retried by operations */ }
   try { events.orderCreated(order.getId(), customer.getPhone(), order.getPaymentStatus()); } catch (Exception ignored) { /* order persistence must not fail on notification outage */ }
   return new OrderResponse(order.getId(),customer.getId(),lineItems,total,order.getPaymentStatus(),payment==null?null:payment.paymentUrl(),order.getCreatedAt().toString());
  } catch (Exception e) {
   releaseAll(reserved);
   if (e instanceof ResponseStatusException r) throw r;
   throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Không thể hoàn tất đơn hàng: kiểm tra Inventory/Payment service");
  }
 }

 private Stock stock(long id) {
  try { return http.getForObject(inventoryUrl+"/api/inventory/{id}",Stock.class,id); }
  catch(Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Inventory service chưa sẵn sàng"); }
 }
 private void reserve(RequestedItem item) {
  try { http.postForObject(inventoryUrl+"/api/inventory/reserve",new StockRequest(item.productId(),item.quantity()),Stock.class); }
  catch(org.springframework.web.client.HttpStatusCodeException e) {
   if(e.getStatusCode().value()==409) throw new ResponseStatusException(HttpStatus.CONFLICT,"Không đủ hàng tồn kho cho sản phẩm "+item.productId());
   if(e.getStatusCode().value()==404) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy sản phẩm trong kho");
   throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Inventory service lỗi");
  } catch(Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Inventory service chưa sẵn sàng"); }
 }
 private void releaseAll(List<RequestedItem> items) {
  for(RequestedItem item:items) try { http.postForObject(inventoryUrl+"/api/inventory/release",new StockRequest(item.productId(),item.quantity()),Stock.class); } catch(Exception ignored) { }
 }
 @GetMapping("/health") public Map<String,String> health(){return Map.of("status","UP");}
 private boolean blank(String s){return s==null||s.isBlank();}
 record Product(long id,String name,String description,long price,String imageUrl,int stock) implements java.io.Serializable {}
 record RequestedItem(long productId,int quantity){}
 record OrderRequest(String customerName,String phone,String address,List<RequestedItem> items){}
 record PaymentRequest(long orderId,BigDecimal amount,String currency){}
 record PaymentResult(long paymentId,long orderId,String status,String paymentUrl){}
 record OrderResponse(long orderId,long customerId,List<Map<String,Object>> items,BigDecimal total,String paymentStatus,String paymentUrl,String createdAt){}
 record Stock(long productId,String productName,int availableQuantity){}
 record StockRequest(long productId,int quantity){}
 record ShipmentRequest(long orderId,String address){}
}
@Configuration class HttpConfig { @Bean RestTemplate restTemplate(RestTemplateBuilder b){return b.build();} }
