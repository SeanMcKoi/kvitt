package com.backend.apigateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()

                .route("auth-service", route -> route
                        .path("/api/auth/**")
                        .uri("http://auth-service:8081"))

                .route("receipt-service", route -> route
                        .path("/api/receipts/**")
                        .uri("http://receipt-service:8082"))

                .route("analytics-service", route -> route
                        .path("/api/analytics/**")
                        .uri("http://analytics-service:8083"))

                .route("budget-service", route -> route
                        .path("/api/budget/**")
                        .uri("http://budget-service:8084"))

                .build();
    }
}