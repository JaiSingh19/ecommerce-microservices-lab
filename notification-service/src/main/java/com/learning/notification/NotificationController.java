package com.learning.notification;
import org.springframework.web.bind.annotation.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
@RestController
@RequestMapping("/notifications")
public class NotificationController {
 private final NotificationStore store;
 public NotificationController(NotificationStore store) { this.store=store; }
 @GetMapping public List<String> all(@RequestHeader("X-Authenticated-User") Long userId) {
  return store.forUser(userId);
 }
 @PostMapping public String send(@RequestHeader("X-Authenticated-User") Long userId,
                                 @RequestBody String message) {
  store.add(userId, message);
  return "Notification accepted";
 }
 @Component
 public static class OrderEventListener {
  private final NotificationStore store;
  public OrderEventListener(NotificationStore store) { this.store=store; }
  @KafkaListener(topics="order-events", groupId="notification-service")
  public void onOrderEvent(String event) {
   String[] parts = event.split(":", -1);
   if (parts.length != 3
       || (!"ORDER_CONFIRMED".equals(parts[0]) && !"ORDER_PAYMENT_FAILED".equals(parts[0]))) {
    System.err.println("Ignoring malformed order event: " + event);
    return;
   }
   try {
    String message = "ORDER_CONFIRMED".equals(parts[0])
     ? "Order #" + parts[1] + " confirmed"
     : "Payment failed for order #" + parts[1] + ". Please try again later.";
    store.add(Long.valueOf(parts[2]), message);
   } catch (NumberFormatException exception) {
    System.err.println("Ignoring order event with invalid user id: " + event);
   }
  }
 }
}
