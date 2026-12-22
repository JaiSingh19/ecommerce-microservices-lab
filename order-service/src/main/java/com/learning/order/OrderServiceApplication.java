package com.learning.order;
import com.learning.auth.JwtServletFilterConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Import;
@SpringBootApplication
@EnableDiscoveryClient
@Import(JwtServletFilterConfiguration.class)
public class OrderServiceApplication {
 public static void main(String[] args) { SpringApplication.run(OrderServiceApplication.class,args); }
}
