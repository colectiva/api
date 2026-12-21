package com.colectiva.api.services.security.impl;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {
    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    static final long EXPIRATION_TIME = 86_400_000; // 24 h
    private static final int MIN_KEY_BYTES = 32; // 256 bits

    private final SecretKey key;

    /** Sin clave configurada: genera una aleatoria (los tokens se invalidan al reiniciar). */
    public JwtService() {
        this("");
    }

    @Autowired
    public JwtService(@Value("${JWT_SECRET:}") String base64Secret) {
        if (base64Secret == null || base64Secret.isBlank()) {
            log.warn("JWT_SECRET no está definida: se usa una clave aleatoria y los tokens se invalidan al reiniciar la API");
            this.key = Jwts.SIG.HS256.key().build();
            return;
        }
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(base64Secret.trim());
        } catch (RuntimeException e) {
            throw new IllegalStateException("JWT_SECRET debe estar en base64", e);
        }
        if (bytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 256 bits (32 bytes)");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    public String generateToken(String email) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date(now))
                .expiration(new Date(now + EXPIRATION_TIME))
                .signWith(key)
                .compact();
    }

    public String extractUsername(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }
}
