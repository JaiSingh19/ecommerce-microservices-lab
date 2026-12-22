package com.learning.gateway;

import com.learning.auth.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {
    private static final Pattern USER_RESOURCE_PATH =
            Pattern.compile("^/user-service/users/(\\d+)$");
    private final TokenService tokenService;

    public JwtAuthenticationFilter(@Value("${app.jwt.secret}") String jwtSecret) {
        this.tokenService = new TokenService(jwtSecret);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getRawPath();
        if (isPublicPath(path) || !isServiceApiPath(path)) {
            return chain.filter(exchange);
        }

        String authorization = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return unauthorized(exchange);
        }

        try {
            Long userId = tokenService.userId(authorization.substring(7));
            Matcher userResource = USER_RESOURCE_PATH.matcher(path);
            if (userResource.matches() && !userId.equals(Long.valueOf(userResource.group(1)))) {
                exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                return exchange.getResponse().setComplete();
            }
            return chain.filter(exchange.mutate()
                    .request(exchange.getRequest().mutate()
                            .headers(headers -> headers.set("X-Authenticated-User", userId.toString()))
                            .build())
                    .build());
        } catch (RuntimeException exception) {
            return unauthorized(exchange);
        }
    }

    private boolean isPublicPath(String path) {
        return "/user-service/auth/register".equals(path)
                || "/user-service/auth/login".equals(path);
    }

    private boolean isServiceApiPath(String path) {
        return path.startsWith("/user-service/")
                || path.startsWith("/order-service/")
                || path.startsWith("/payment-service/")
                || path.startsWith("/notification-service/");
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
