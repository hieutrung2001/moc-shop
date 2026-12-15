package vn.demo.payment;
import org.springframework.web.bind.annotation.*; import org.springframework.http.HttpStatus; import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal; import java.util.concurrent.atomic.AtomicLong;
@RestController @RequestMapping("/api/payments")
public class PaymentController {
 private final AtomicLong ids=new AtomicLong(5000);
 @PostMapping public PaymentResponse create(@RequestBody PaymentRequest r){
  if(r.orderId()<=0||r.amount()==null||r.amount().compareTo(BigDecimal.ZERO)<=0||!"VND".equals(r.currency())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Thông tin thanh toán không hợp lệ");
  // Demo only: this creates a simulated pending payment; no money is charged.
  long id=ids.incrementAndGet(); return new PaymentResponse(id,r.orderId(),"PENDING","/demo-payment/"+id);
 }
 @GetMapping("/health") public String health(){return "UP";}
 public record PaymentRequest(long orderId,BigDecimal amount,String currency){}
 public record PaymentResponse(long paymentId,long orderId,String status,String paymentUrl){}
}
