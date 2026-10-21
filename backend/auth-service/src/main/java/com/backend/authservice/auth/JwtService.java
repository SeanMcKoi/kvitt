package com.backend.authservice.auth;

import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.Map;

/**
 * Signs tokens with an RSA private key (RS256). Other services verify them with the public key
 * from /.well-known/jwks.json, so only this service can issue tokens.
 */
@Service
public class JwtService {

    private final RSAPrivateCrtKey privateKey;
    private final RSAPublicKey publicKey;
    private final String keyId;
    private final String issuer;
    private final long expiration;

    public JwtService(
            @Value("${jwt.private-key}") String privateKeyPem,
            @Value("${jwt.issuer}") String issuer,
            @Value("${jwt.expiration}") long expiration
    ) throws GeneralSecurityException {
        this.privateKey = parsePrivateKey(privateKeyPem);
        this.publicKey = (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(
                new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent())
        );
        this.keyId = base64Url(MessageDigest.getInstance("SHA-256").digest(publicKey.getEncoded()))
                .substring(0, 16);
        this.issuer = issuer;
        this.expiration = expiration;
    }

    public String generateToken(String email, Long userId) {
        Date now = new Date();

        return Jwts.builder()
                .header().keyId(keyId).and()
                .issuer(issuer)
                .subject(email)
                .claim("userId", userId)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expiration))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    /** The public key as a JSON Web Key (RFC 7517). */
    public Map<String, Object> publicJwk() {
        return Map.of(
                "kty", "RSA",
                "use", "sig",
                "alg", "RS256",
                "kid", keyId,
                "n", base64Url(unsigned(publicKey.getModulus())),
                "e", base64Url(unsigned(publicKey.getPublicExponent()))
        );
    }

    /** Accepts a PKCS#8 key ("BEGIN PRIVATE KEY"), as PEM or as its base64 on one line. */
    private static RSAPrivateCrtKey parsePrivateKey(String pem) throws GeneralSecurityException {
        if (pem.contains("BEGIN RSA PRIVATE KEY")) {
            throw new IllegalArgumentException(
                    "JWT_PRIVATE_KEY must be PKCS#8; convert it with: openssl pkcs8 -topk8 -nocrypt"
            );
        }

        String base64 = pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");

        return (RSAPrivateCrtKey) KeyFactory.getInstance("RSA").generatePrivate(
                new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64))
        );
    }

    // JWK numbers are unsigned big-endian, without the sign byte BigInteger may add
    private static byte[] unsigned(BigInteger value) {
        byte[] bytes = value.toByteArray();
        return bytes[0] == 0 ? Arrays.copyOfRange(bytes, 1, bytes.length) : bytes;
    }

    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
