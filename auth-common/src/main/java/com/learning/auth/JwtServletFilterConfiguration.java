package com.learning.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Collections;

@Configuration
public class JwtServletFilterConfiguration {
    @Bean
    public FilterRegistrationBean<JwtServletFilter> jwtServletFilter(
            @Value("${app.jwt.secret}") String jwtSecret) {
        FilterRegistrationBean<JwtServletFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new JwtServletFilter(new TokenService(jwtSecret)));
        registration.setUrlPatterns(Collections.singletonList("/*"));
        registration.setOrder(Integer.MIN_VALUE);
        return registration;
    }
}
