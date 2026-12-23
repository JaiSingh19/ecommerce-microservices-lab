package com.learning.order;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;
@RestController
@RequestMapping("/orders")
public class OrderController {
 private final OrderWorkflow workflow;
 public OrderController(OrderWorkflow workflow){this.workflow=workflow;}
 @PostMapping public Order create(@RequestHeader("X-Authenticated-User") Long userId,
                                  @RequestHeader("Authorization") String authorization,
                                  @RequestBody CreateOrderRequest request){
  return workflow.place(userId, authorization, request);}
 @GetMapping public java.util.List<Order> all(@RequestHeader("X-Authenticated-User") Long userId){
  return workflow.all(userId);}
 @GetMapping("/{id}") public Order get(@RequestHeader("X-Authenticated-User") Long userId,
                                       @PathVariable Long id){return workflow.get(id, userId);}
 public static class CreateOrderRequest {
  private Double amount;
  public Double getAmount(){return amount;} public void setAmount(Double v){amount=v;}
 }
}
@Service
class OrderWorkflow {
 private static final int PAYMENT_RETRIES = 3;
 private static final long PAYMENT_RETRY_DELAY_MILLIS = 1000L;
 private final OrderRepository repository;
 private final RestTemplate restTemplate;
 private final KafkaTemplate<String,String> kafka;
 OrderWorkflow(OrderRepository repository, RestTemplate restTemplate, KafkaTemplate<String,String> kafka){
  this.repository=repository;this.restTemplate=restTemplate;this.kafka=kafka;
 }
 public Order place(Long userId, String authorization, OrderController.CreateOrderRequest request){
  if (request.getAmount() == null || !Double.isFinite(request.getAmount()) || request.getAmount() <= 0) {
   throw new IllegalArgumentException("Order amount must be greater than zero");
  }
  // Validate the authenticated account via service discovery before creating the order.
  HttpHeaders headers = new HttpHeaders();
  headers.set("Authorization", authorization);
  headers.set("X-Authenticated-User", userId.toString());
  HttpEntity<Void> authenticatedRequest = new HttpEntity<>(headers);
  restTemplate.exchange("http://user-service/users/"+userId, HttpMethod.GET,
   authenticatedRequest, String.class);
  Order order=repository.save(new Order(userId,request.getAmount(),"PENDING"));
  try {
   // Educational Saga orchestration step: request payment.
   HttpHeaders paymentHeaders = new HttpHeaders();
   paymentHeaders.set("Authorization", authorization);
   paymentHeaders.set("X-Authenticated-User", userId.toString());
   paymentHeaders.setContentType(MediaType.APPLICATION_JSON);
   paymentHeaders.setAccept(java.util.Collections.singletonList(MediaType.APPLICATION_JSON));
   HttpEntity<PaymentRequest> paymentRequest = new HttpEntity<>(
    new PaymentRequest("Order-"+order.getId(), "CREATED"), paymentHeaders);
   requestPaymentWithRetries(paymentRequest);
   order.setStatus("CONFIRMED");
   repository.save(order);
   kafka.send("order-events","ORDER_CONFIRMED:"+order.getId()+":"+userId);
   return order;
  } catch(Exception ex) {
   // Compensation/status update. A production Saga needs durable state and real refund logic.
   order.setStatus("PAYMENT_FAILED");
   repository.save(order);
   kafka.send("order-events","ORDER_PAYMENT_FAILED:"+order.getId()+":"+userId);
   throw ex;
  }
 }
 private void requestPaymentWithRetries(HttpEntity<PaymentRequest> paymentRequest) {
  for (int retry = 0; ; retry++) {
   try {
    restTemplate.exchange("http://payment-service/payments", HttpMethod.POST,
     paymentRequest, String.class);
    return;
   } catch (ResourceAccessException | HttpServerErrorException exception) {
    if (retry >= PAYMENT_RETRIES) {
     throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
      "Payment service is still unavailable after 3 retries. Please try again later.", exception);
    }
    try {
     Thread.sleep(PAYMENT_RETRY_DELAY_MILLIS);
    } catch (InterruptedException interrupted) {
     Thread.currentThread().interrupt();
     throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
      "Payment service request was interrupted. Please try again later.", interrupted);
    }
   }
  }
 }
 public java.util.List<Order> all(Long userId){return repository.findAllByUserId(userId);}
 public Order get(Long id, Long userId){return repository.findByIdAndUserId(id, userId)
   .orElseThrow(() -> new IllegalArgumentException("Order not found"));}
 public static class PaymentRequest {
  private String name; private String status;
  PaymentRequest(String name,String status){this.name=name;this.status=status;}
  public String getName(){return name;} public String getStatus(){return status;}
 }
}
@Configuration
class OrderClientConfiguration {
 @Bean @LoadBalanced RestTemplate restTemplate(){return new RestTemplate();}
}
