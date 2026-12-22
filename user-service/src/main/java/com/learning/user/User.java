package com.learning.user;
import javax.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
@Entity
@Table(name = "users")
public class User {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private String name;
 @Column(unique = true) private String email;
 @JsonIgnore
 private String passwordHash;
 private String status;
 public User() {}
 public User(String name, String email, String passwordHash, String status) {
  this.name=name; this.email=email; this.passwordHash=passwordHash; this.status=status;
 }
 public Long getId() { return id; }
 public String getName() { return name; }
 public void setName(String name) { this.name=name; }
 public String getEmail() { return email; }
 public String getPasswordHash() { return passwordHash; }
 public String getStatus() { return status; }
 public void setStatus(String status) { this.status=status; }
}
