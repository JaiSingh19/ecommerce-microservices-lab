package com.learning.user;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/users")
public class UserController {
 private final UserRepository repository;
 public UserController(UserRepository repository) { this.repository=repository; }

 @GetMapping("/{id}") public User get(@PathVariable Long id) { return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("User not found: "+id)); }
 @GetMapping public User current(@RequestHeader("X-Authenticated-User") Long userId) {
  return repository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found: "+userId));
 }

}
