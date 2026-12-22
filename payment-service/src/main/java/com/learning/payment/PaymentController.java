package com.learning.payment;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/payments")
public class PaymentController {
 private final PaymentRepository repository;
 public PaymentController(PaymentRepository repository) { this.repository=repository; }

 @PostMapping public Payment create(@RequestHeader("X-Authenticated-User") Long userId,
                                    @RequestBody Payment payment) {
  payment.setUserId(userId);
  return repository.save(payment);
 }
 @GetMapping("/{id}") public Payment get(@RequestHeader("X-Authenticated-User") Long userId,
                                         @PathVariable Long id) {
  return repository.findByIdAndUserId(id, userId)
   .orElseThrow(() -> new IllegalArgumentException("Payment not found: "+id));
 }
 @GetMapping public java.util.List<Payment> all(@RequestHeader("X-Authenticated-User") Long userId) {
  return repository.findAllByUserId(userId);
 }

}
