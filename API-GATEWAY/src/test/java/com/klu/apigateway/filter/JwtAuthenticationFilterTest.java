package com.klu.apigateway.filter;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("API Gateway JwtAuthenticationFilter Tests (JUnit 5 + AssertJ)")
class JwtAuthenticationFilterTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter();
        ReflectionTestUtils.setField(filter, "jwtSecret", SECRET);
    }

    private String createToken(String email, Long userId, String role, long ttlMillis) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET));
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("role", role)
                .issuedAt(new Date(System.currentTimeMillis() - 1000))
                .expiration(new Date(System.currentTimeMillis() + ttlMillis))
                .signWith(key)
                .compact();
    }

    @Test
    @DisplayName("Allows public GET /bookings/slots without JWT")
    void allowsPublicBookingSlots() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/bookings/slots");
        MockHttpServletResponse res = new MockHttpServletResponse();
        AtomicReference<Boolean> invoked = new AtomicReference<>(false);

        FilterChain chain = (r, s) -> invoked.set(true);
        filter.doFilter(req, res, chain);

        assertThat(invoked.get()).isTrue();
        assertThat(res.getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("Rejects protected endpoint without Authorization header")
    void rejectsMissingToken() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/vehicles");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, (r, s) -> {});

        assertThat(res.getStatus()).isEqualTo(401);
        assertThat(res.getContentAsString()).contains("Missing or invalid JWT token");
    }

    @Test
    @DisplayName("Rejects expired JWT with dedicated expiration message")
    void rejectsExpiredToken() throws Exception {
        String expired = createToken("alice@example.com", 5L, "CUSTOMER", -60_000L);
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/billing/my-invoices");
        req.addHeader("Authorization", "Bearer " + expired);
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, (r, s) -> {});

        assertThat(res.getStatus()).isEqualTo(401);
        assertThat(res.getContentAsString()).contains("JWT token has expired");
    }

    @Test
    @DisplayName("Injects trusted X-User-* headers and overrides spoofed client headers")
    void injectsTrustedHeadersAndStripsSpoofedOnes() throws Exception {
        String token = createToken("customer@example.com", 77L, "CUSTOMER", 3600_000L);
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/bookings/my");
        req.addHeader("Authorization", "Bearer " + token);
        req.addHeader("X-User-Role", "ADMIN");
        req.addHeader("X-User-Email", "spoof@evil.com");
        MockHttpServletResponse res = new MockHttpServletResponse();

        AtomicReference<HttpServletRequest> forwarded = new AtomicReference<>();
        filter.doFilter(req, res, (r, s) -> forwarded.set((HttpServletRequest) r));

        assertThat(forwarded.get()).isNotNull();
        assertThat(forwarded.get().getHeader("X-User-Id")).isEqualTo("77");
        assertThat(forwarded.get().getHeader("X-User-Email")).isEqualTo("customer@example.com");
        assertThat(forwarded.get().getHeader("X-User-Role")).isEqualTo("CUSTOMER");
    }
}
