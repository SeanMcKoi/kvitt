package com.backend.authservice.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTests {

    @Test
    void tokenVerifiesWithThePublishedKey() throws Exception {
        JwtService jwtService = new JwtService(pem(newPrivateKey()), "kvitt-auth-service", 60_000);

        Map<String, Object> jwk = jwtService.publicJwk();
        Jws<Claims> token = Jwts.parser()
                .verifyWith(publicKeyOf(jwk))
                .build()
                .parseSignedClaims(jwtService.generateToken("demo@user.com", 7L));

        assertEquals(jwk.get("kid"), token.getHeader().getKeyId());
        assertEquals("RS256", token.getHeader().getAlgorithm());
        assertEquals("kvitt-auth-service", token.getPayload().getIssuer());
        assertEquals("demo@user.com", token.getPayload().getSubject());
        assertEquals(7L, token.getPayload().get("userId", Long.class));
    }

    @Test
    void acceptsTheKeyAsOneBase64Line() throws Exception {
        String base64 = Base64.getEncoder().encodeToString(newPrivateKey());

        JwtService jwtService = new JwtService(base64, "kvitt-auth-service", 60_000);

        Jwts.parser()
                .verifyWith(publicKeyOf(jwtService.publicJwk()))
                .build()
                .parseSignedClaims(jwtService.generateToken("demo@user.com", 7L));
    }

    @Test
    void rejectsPkcs1Keys() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService(
                "-----BEGIN RSA PRIVATE KEY-----\nAAAA\n-----END RSA PRIVATE KEY-----",
                "kvitt-auth-service",
                60_000
        ));
    }

    private static byte[] newPrivateKey() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair().getPrivate().getEncoded();
    }

    private static String pem(byte[] pkcs8) {
        return "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(pkcs8)
                + "\n-----END PRIVATE KEY-----\n";
    }

    private static PublicKey publicKeyOf(Map<String, Object> jwk) throws Exception {
        Base64.Decoder decoder = Base64.getUrlDecoder();

        return KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(
                new BigInteger(1, decoder.decode((String) jwk.get("n"))),
                new BigInteger(1, decoder.decode((String) jwk.get("e")))
        ));
    }
}
