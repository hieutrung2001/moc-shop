package vn.demo.shipping;
import org.springframework.http.HttpStatus;import org.springframework.web.bind.annotation.*;import org.springframework.web.server.ResponseStatusException;import java.util.*;
@RestController @RequestMapping("/api/shipments") public class ShippingController{private final ShipmentRepository repo;public ShippingController(ShipmentRepository r){repo=r;}
@PostMapping public Shipment create(@RequestBody CreateRequest r){if(r.orderId()==null||r.orderId()<1||r.address()==null||r.address().isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"orderId và address bắt buộc");return repo.findByOrderId(r.orderId()).orElseGet(()->repo.save(new Shipment(r.orderId(),r.address().trim())));}
@GetMapping("/{orderId}") public Shipment get(@PathVariable Long orderId){return repo.findByOrderId(orderId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
@PatchMapping("/{orderId}/status") public Shipment status(@PathVariable Long orderId,@RequestBody StatusRequest r){if(!Set.of("CREATED","PICKED_UP","IN_TRANSIT","DELIVERED","CANCELLED").contains(r.status()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Trạng thái không hợp lệ");Shipment s=get(orderId);s.setStatus(r.status());return repo.save(s);}
@GetMapping("/health") public Map<String,String> health(){return Map.of("status","UP");}public record CreateRequest(Long orderId,String address){}public record StatusRequest(String status){}
}
