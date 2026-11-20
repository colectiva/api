package com.colectiva.api.services.security;

import com.colectiva.api.services.security.impl.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.Key;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private final JwtService service = new JwtService();

    @Test
    void generatedTokenRoundTripsAndRejectsOtherSignatures() {
        assertEquals("user@example.test", service.extractUsername(service.generateToken("user@example.test")));
        String otherKey = Jwts.builder().setSubject("user@example.test")
                .signWith(Keys.secretKeyFor(SignatureAlgorithm.HS256)).compact();
        assertThrows(JwtException.class, () -> service.extractUsername(otherKey));
    }

    @Test
    void rejectsExpiredTokenWithValidSignature() {
        Key key = (Key) ReflectionTestUtils.getField(JwtService.class, "SECRET_KEY");
        String token = Jwts.builder().setSubject("user@example.test")
                .setExpiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(key).compact();
        assertThrows(ExpiredJwtException.class, () -> service.extractUsername(token));
    }
}
