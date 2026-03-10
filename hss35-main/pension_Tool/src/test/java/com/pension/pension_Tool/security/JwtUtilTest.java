package com.pension.pension_Tool.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.junit.jupiter.api.Test;

import com.pension.pension_Tool.security.jwt.JwtUtil;

import java.lang.reflect.Field;
import java.security.Key;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;


class JwtUtilTest {

    private final JwtUtil jwtUtil = new JwtUtil();

    //Generates a JWT, validates signature/expiry, and checks subject + ~10h expiration window
    @Test
    void generateToken_extractFields_validate_ok() {
        String email = "user@example.com";

        String token = jwtUtil.generateToken(email);

        // validate signature & expiry
        assertThat(jwtUtil.validateToken(token)).isTrue();

        // subject
        assertThat(jwtUtil.extractUsername(token)).isEqualTo(email);

        // expiration is ~10h from now (we allow a window)
        var exp = jwtUtil.extractExpiration(token).toInstant();
        var now = Instant.now();
        assertThat(exp).isAfter(now.plusSeconds(9 * 3600));   // > 9 hours
        assertThat(exp).isBefore(now.plusSeconds(11 * 3600)); // < 11 hours
    }

    //Ensures a tampered token fails validation (signature broken)
    @Test
    void validateToken_returnsFalse_whenTokenTampered() {
        String token = jwtUtil.generateToken("user@example.com");

        // Tamper the token (breaks signature)
        String tampered = token + "x";

        assertThat(jwtUtil.validateToken(tampered)).isFalse();
    }

    //Confirms an expired token is considered invalid (built with same signing key)
    @Test
    void validateToken_returnsFalse_whenTokenExpired() throws Exception {
        // Build an already-expired token using the SAME signing key as JwtUtil
        Key key = reflectSigningKey(jwtUtil);

        String expired = Jwts.builder()
                .setSubject("u@ex.com")
                .setIssuedAt(Date.from(Instant.now().minusSeconds(7200)))   // issued 2h ago
                .setExpiration(Date.from(Instant.now().minusSeconds(3600))) // expired 1h ago
                .signWith(SignatureAlgorithm.HS256, key)
                .compact();

        assertThat(jwtUtil.validateToken(expired)).isFalse();
    }

    // Helper: reflect the private signing key so we can craft controlled tokens for tests
    private static Key reflectSigningKey(JwtUtil util) throws Exception {
        Field f = JwtUtil.class.getDeclaredField("key");
        f.setAccessible(true);
        return (Key) f.get(util);
    }
}
