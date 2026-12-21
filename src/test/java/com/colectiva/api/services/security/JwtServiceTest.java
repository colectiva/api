package com.colectiva.api.services.security;

import com.colectiva.api.services.security.impl.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final byte[] SECRET = "0123456789abcdef0123456789abcdef-test-only".getBytes();
    private static final String BASE64_SECRET = Encoders.BASE64.encode(SECRET);

    @Test
    void generatedTokenRoundTripsAndRejectsOtherSignatures() {
        JwtService service = new JwtService(BASE64_SECRET);
        assertEquals("user@example.test", service.extractUsername(service.generateToken("user@example.test")));
        String otherKey = Jwts.builder().subject("user@example.test")
                .signWith(Jwts.SIG.HS256.key().build()).compact();
        assertThrows(JwtException.class, () -> service.extractUsername(otherKey));
    }

    @Test
    void rejectsExpiredTokenWithValidSignature() {
        JwtService service = new JwtService(BASE64_SECRET);
        SecretKey key = Keys.hmacShaKeyFor(SECRET);
        String token = Jwts.builder().subject("user@example.test")
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(key).compact();
        assertThrows(ExpiredJwtException.class, () -> service.extractUsername(token));
    }

    @Test
    void configuredSecretSurvivesRestartAndRandomKeyDoesNot() {
        String token = new JwtService(BASE64_SECRET).generateToken("user@example.test");
        assertEquals("user@example.test", new JwtService(BASE64_SECRET).extractUsername(token));

        String randomToken = new JwtService("").generateToken("user@example.test");
        assertThrows(JwtException.class, () -> new JwtService("").extractUsername(randomToken));
    }

    @Test
    void rejectsShortOrNonBase64Secrets() {
        assertThrows(IllegalStateException.class, () -> new JwtService(Encoders.BASE64.encode(new byte[16])));
        assertThrows(IllegalStateException.class, () -> new JwtService("no es base64 !!"));
    }
}
