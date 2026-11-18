package com.backend.authservice.auth;

import com.backend.authservice.support.ServiceTest;
import com.backend.authservice.user.CreateUserRequest;
import com.backend.authservice.user.UserRepository;
import com.backend.authservice.user.UserService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ServiceTest
class AuthFlowTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void seededDemoUserCanLogInWithTheDocumentedPassword() throws Exception {
        LoginResponse response = authService.login(new LoginRequest("demo@user.com", "password123"));

        Claims claims = verify(response.token());

        assertThat(response.id()).isEqualTo(1L);
        assertThat(claims.getSubject()).isEqualTo("demo@user.com");
        assertThat(claims.get("userId", Long.class)).isEqualTo(1L);
    }

    @Test
    void wrongPasswordAndUnknownEmailGetTheSameAnswer() {
        assertThatThrownBy(() -> authService.login(new LoginRequest("demo@user.com", "wrong")))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(e.getReason()).isEqualTo("Invalid email or password");
                });
        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@user.com", "password123")))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(e.getReason()).isEqualTo("Invalid email or password");
                });
    }

    @Test
    void registeredUserIsStoredHashedAndCanLogIn() throws Exception {
        var created = userService.createUser(new CreateUserRequest("new@user.com", "s3cret-pass"));

        assertThat(userRepository.findByEmail("new@user.com").orElseThrow().getPassword())
                .isNotEqualTo("s3cret-pass")
                .startsWith("$2");

        LoginResponse response = authService.login(new LoginRequest("new@user.com", "s3cret-pass"));

        assertThat(response.id()).isEqualTo(created.id()).isNotEqualTo(1L);
        assertThat(verify(response.token()).get("userId", Long.class)).isEqualTo(created.id());
    }

    @Test
    void emailCanOnlyBeRegisteredOnce() {
        assertThatThrownBy(() -> userService.createUser(new CreateUserRequest("demo@user.com", "another")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    private Claims verify(String token) throws Exception {
        Map<String, Object> jwk = jwtService.publicJwk();
        Base64.Decoder decoder = Base64.getUrlDecoder();
        PublicKey key = KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(
                new BigInteger(1, decoder.decode((String) jwk.get("n"))),
                new BigInteger(1, decoder.decode((String) jwk.get("e")))
        ));

        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
