package vn.demo.shop;
import jakarta.persistence.*;
@Entity @Table(name="customers", indexes=@Index(name="idx_customer_phone", columnList="phone", unique=true))
public class Customer {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false, unique=true) private String phone;
 @Column(nullable=false) private String address;
 public Long getId(){return id;} public String getName(){return name;} public void setName(String v){name=v;}
 public String getPhone(){return phone;} public void setPhone(String v){phone=v;} public String getAddress(){return address;} public void setAddress(String v){address=v;}
}
