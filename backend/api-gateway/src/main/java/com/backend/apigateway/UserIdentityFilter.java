package com.backend.apigateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Makes the JWT the only source of the caller's identity. The services identify the user by the
 * X-User-Id header (receipt- and notification-service) or a {userId} path segment (analytics- and
 * budget-service), both of which the browser controls. This filter:
 *
 * <ul>
 *     <li>replaces any X-User-Id sent by the client with the userId claim from the validated token
 *     (and strips it from unauthenticated requests), and</li>
 *     <li>rejects requests whose {userId} path segment is not the caller's own id.</li>
 * </ul>
 */
@Component
public class UserIdentityFilter implements GlobalFilter, Ordered {

    static final String USER_ID_HEADER = "X-User-Id";

    private static final Pattern USER_ID_IN_PATH =
            Pattern.compile("^/api/(?:analytics/user|budget)/([^/]+)");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .filter(JwtAuthenticationToken.class::isInstance)
                .map(principal -> userIdOf((JwtAuthenticationToken) principal))
                .defaultIfEmpty(Optional.empty())
                .flatMap(userId -> {

                    String path = exchange.getRequest().getPath().value();
                    Matcher matcher = USER_ID_IN_PATH.matcher(path);

                    if (matcher.find()
                            && (userId.isEmpty() || !matcher.group(1).equals(userId.get()))) {
                        exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                        return exchange.getResponse().setComplete();
                    }

                    ServerHttpRequest request = exchange.getRequest()
                            .mutate()
                            .headers(headers -> {
                                headers.remove(USER_ID_HEADER);
                                userId.ifPresent(id -> headers.set(USER_ID_HEADER, id));
                            })
                            .build();

                    return chain.filter(exchange.mutate().request(request).build());
                });
    }

    private Optional<String> userIdOf(JwtAuthenticationToken token) {
        Object claim = token.getToken().getClaims().get("userId");
        return Optional.ofNullable(claim).map(Object::toString);
    }

    @Override
    public int getOrder() {
        // Before the routing filters, so the forwarded request carries the rewritten header
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
