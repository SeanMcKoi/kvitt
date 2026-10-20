package com.backend.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class UserIdentityFilterTests {

    private final UserIdentityFilter filter = new UserIdentityFilter();

    private static Principal tokenFor(long userId) {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "HS384")
                .subject("demo@user.com")
                .claim("userId", userId)
                .build();

        return new JwtAuthenticationToken(jwt);
    }

    private static ServerWebExchange exchange(MockServerHttpRequest request, Principal principal) {
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        return principal == null
                ? exchange
                : exchange.mutate().principal(Mono.just(principal)).build();
    }

    /** Runs the filter and returns the request the chain received, or null if it was not called. */
    private static ServerWebExchange run(UserIdentityFilter filter, ServerWebExchange exchange) {
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        return forwarded.get();
    }

    @Test
    void replacesSpoofedHeaderWithUserIdFromToken() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/notifications")
                .header("X-User-Id", "2")
                .build();

        ServerWebExchange forwarded = run(filter, exchange(request, tokenFor(1)));

        assertNotNull(forwarded);
        assertEquals("1", forwarded.getRequest().getHeaders().getFirst("X-User-Id"));
        assertEquals(1, forwarded.getRequest().getHeaders().get("X-User-Id").size());
    }

    @Test
    void addsHeaderWhenClientSentNone() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/receipts").build();

        ServerWebExchange forwarded = run(filter, exchange(request, tokenFor(7)));

        assertEquals("7", forwarded.getRequest().getHeaders().getFirst("X-User-Id"));
    }

    @Test
    void stripsHeaderFromUnauthenticatedRequests() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/auth/login")
                .header("X-User-Id", "1")
                .build();

        ServerWebExchange forwarded = run(filter, exchange(request, null));

        assertNotNull(forwarded);
        assertNull(forwarded.getRequest().getHeaders().getFirst("X-User-Id"));
    }

    @Test
    void rejectsAnotherUsersIdInBudgetPath() {
        ServerWebExchange exchange = exchange(
                MockServerHttpRequest.get("/api/budget/2/summary").build(),
                tokenFor(1)
        );

        assertNull(run(filter, exchange));
        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
    }

    @Test
    void rejectsAnotherUsersIdInAnalyticsPath() {
        ServerWebExchange exchange = exchange(
                MockServerHttpRequest.get("/api/analytics/user/2/summary").build(),
                tokenFor(1)
        );

        assertNull(run(filter, exchange));
        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
    }

    @Test
    void allowsOwnIdInPath() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/budget/1").build();

        assertNotNull(run(filter, exchange(request, tokenFor(1))));
    }
}
