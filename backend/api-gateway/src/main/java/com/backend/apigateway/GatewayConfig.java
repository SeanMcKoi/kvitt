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
                        .uri("lb://auth-service"))

                .route("receipt-service", route -> route
                        .path("/api/receipts/**")
                        .uri("lb://receipt-service"))

                .route("analytics-service", route -> route
                        .path("/api/analytics/**")
                        .uri("lb://analytics-service"))

                .route("budget-service", route -> route
                        .path("/api/budget/**")
                        .uri("lb://budget-service"))

                .route("notification-service", route -> route
                        .path("/api/notifications/**")
                        .uri("lb://notification-service"))

                .build();
    }
}