package com.klu.apigateway;

import com.klu.apigateway.exception.GlobalGatewayExceptionHandler;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import javax.crypto.SecretKey;
import java.net.SocketTimeoutException;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("API Gateway Integration, Security & Resilience Tests")
class GatewayIntegrationTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GlobalGatewayExceptionHandler gatewayExceptionHandler;

    private String generateToken(String email, Long userId, String role, long ttlMillis) {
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
    @DisplayName("Actuator health endpoint is publicly accessible on Gateway")
    void actuatorHealthAccessible() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("CORS preflight OPTIONS request succeeds for frontend origin")
    void corsPreflightAllowed() throws Exception {
        mockMvc.perform(options("/bookings/my")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    @DisplayName("Protected endpoints reject missing JWT with 401")
    void protectedRoutesRequireJwt() throws Exception {
        for (String path : new String[]{"/auth/profile", "/auth/users", "/auth/technicians", "/bookings/my", "/vehicles", "/records/customer", "/billing/my-invoices"}) {
            mockMvc.perform(get(path))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("Unauthorized"))
                    .andExpect(jsonPath("$.message").value("Missing or invalid JWT token"));
        }
    }

    @Test
    @DisplayName("Expired JWT is rejected with dedicated expiration message")
    void expiredJwtRejected() throws Exception {
        String expired = generateToken("user@precisionauto.com", 10L, "CUSTOMER", -30_000L);
        mockMvc.perform(get("/auth/profile")
                        .header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("JWT token has expired"));
    }

    @Test
    @DisplayName("Tampered JWT signature is rejected with 401")
    void invalidSignatureRejected() throws Exception {
        String valid = generateToken("user@precisionauto.com", 10L, "CUSTOMER", 60_000L);
        String tampered = valid.substring(0, valid.length() - 3) + "xyz";
        mockMvc.perform(get("/vehicles")
                        .header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    @DisplayName("GlobalGatewayExceptionHandler returns 503 for unavailable downstream service and 504 for timeout")
    void gatewayHandlesDownstreamUnavailableAndTimeout() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/bookings/my");

        ResponseEntity<Map<String, Object>> unavailable = gatewayExceptionHandler.handleDownstreamUnavailable(
                new ResourceAccessException("Connection refused"), req);
        assertThat(unavailable.getStatusCode().value()).isEqualTo(503);
        assertThat(unavailable.getBody()).containsEntry("error", "Service Unavailable");

        ResponseEntity<Map<String, Object>> timeout = gatewayExceptionHandler.handleDownstreamUnavailable(
                new SocketTimeoutException("Read timed out"), req);
        assertThat(timeout.getStatusCode().value()).isEqualTo(504);
        assertThat(timeout.getBody()).containsEntry("error", "Gateway Timeout");
    }

    @Test
    @DisplayName("GlobalGatewayExceptionHandler returns 404 for unknown route")
    void gatewayHandlesNotFound() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/unknown/route");
        ResponseEntity<Map<String, Object>> res = gatewayExceptionHandler.handleNotFound(
                new NoResourceFoundException(org.springframework.http.HttpMethod.GET, "/unknown/route", "Not found"), req);
        assertThat(res.getStatusCode().value()).isEqualTo(404);
        assertThat(res.getBody()).containsEntry("error", "Not Found");
    }
}
