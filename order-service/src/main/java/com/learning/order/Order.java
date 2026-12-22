package com.learning.order;
import javax.persistence.*;
@Entity
@Table(name="orders")
public class Order {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long userId;
 private Double amount;
 private String status;
 public Order() {}
 public Order(Long userId, Double amount, String status) { this.userId=userId; this.amount=amount; this.status=status; }
 public Long getId(){return id;} public Long getUserId(){return userId;}
 public Double getAmount(){return amount;} public String getStatus(){return status;}
 public void setStatus(String status){this.status=status;}
}
