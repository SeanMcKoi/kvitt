package com.backend.apigateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class GatewayConfig {

    private static final List<String> DOCUMENTED_SERVICES = List.of(
            "auth-service",
            "receipt-service",
            "analytics-service",
            "budget-service",
            "notification-service"
    );

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        RouteLocatorBuilder.Builder routes = builder.routes()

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
                        .uri("lb://notification-service"));

        for (String service : DOCUMENTED_SERVICES) {
            routes.route(service + "-api-docs", route -> route
                    .path("/api-docs/" + service)
                    .filters(filter -> filter.setPath("/v3/api-docs"))
                    .uri("lb://" + service));
        }

        return routes.build();
    }
}
