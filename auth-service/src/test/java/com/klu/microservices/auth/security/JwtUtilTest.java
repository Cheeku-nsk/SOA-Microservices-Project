package com.klu.microservices.auth.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JwtUtil Unit Tests (JUnit 5 + AssertJ)")
class JwtUtilTest {

    private static final String TEST_SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secretKey", TEST_SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expirationTime", 3600000L);
    }

    @Test
    @DisplayName("Generates valid JWT with subject, userId, and role claims")
    void generateAndValidateToken() {
        String token = jwtUtil.generateToken("alice@precisionauto.com", 42L, "CUSTOMER");

        assertThat(token).isNotBlank();
        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.validateToken(token, "alice@precisionauto.com")).isTrue();
        assertThat(jwtUtil.extractEmail(token)).isEqualTo("alice@precisionauto.com");
        assertThat(jwtUtil.extractUserId(token)).isEqualTo(42L);
        assertThat(jwtUtil.extractRole(token)).isEqualTo("CUSTOMER");
        assertThat(jwtUtil.extractExpiration(token)).isAfter(new Date());
    }

    @Test
    @DisplayName("Rejects expired JWT tokens cleanly")
    void rejectsExpiredToken() {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET));
        String expiredToken = Jwts.builder()
                .subject("expired@precisionauto.com")
                .claim("userId", 9L)
                .claim("role", "TECHNICIAN")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(key)
                .compact();

        assertThat(jwtUtil.validateToken(expiredToken)).isFalse();
        assertThatThrownBy(() -> jwtUtil.extractEmail(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("Rejects malformed JWT tokens")
    void rejectsMalformedToken() {
        assertThat(jwtUtil.validateToken("not.a.valid.jwt")).isFalse();
    }
}
