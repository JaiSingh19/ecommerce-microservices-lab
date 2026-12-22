package com.learning.payment;
import javax.persistence.*;
@Entity
public class Payment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long userId;
 private String name;
 private String status;
 public Payment() {}
 public Payment(String name, String status) { this.name=name; this.status=status; }
 public Long getId() { return id; }
 public Long getUserId() { return userId; }
 public void setUserId(Long userId) { this.userId=userId; }
 public String getName() { return name; }
 public void setName(String name) { this.name=name; }
 public String getStatus() { return status; }
 public void setStatus(String status) { this.status=status; }
}
