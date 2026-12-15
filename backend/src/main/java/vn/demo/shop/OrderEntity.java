package vn.demo.shop;
import jakarta.persistence.*;
import java.math.BigDecimal; import java.time.Instant;
@Entity @Table(name="orders")
public class OrderEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="customer_id") private Customer customer;
 @Column(nullable=false, columnDefinition="TEXT") private String itemsJson;
 @Column(nullable=false, precision=14, scale=2) private BigDecimal total;
 @Column(nullable=false) private String paymentStatus;
 @Column(nullable=false) private Instant createdAt;
 public Long getId(){return id;} public Customer getCustomer(){return customer;} public void setCustomer(Customer v){customer=v;}
 public String getItemsJson(){return itemsJson;} public void setItemsJson(String v){itemsJson=v;} public BigDecimal getTotal(){return total;} public void setTotal(BigDecimal v){total=v;}
 public String getPaymentStatus(){return paymentStatus;} public void setPaymentStatus(String v){paymentStatus=v;} public Instant getCreatedAt(){return createdAt;} public void setCreatedAt(Instant v){createdAt=v;}
}
