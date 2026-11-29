package com.klu.microservices.book.security;

import com.klu.microservices.book.entity.Customer;
import com.klu.microservices.book.entity.Vehicle;
import com.klu.microservices.book.repository.CustomerRepository;
import com.klu.microservices.book.repository.VehicleRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Book Service Security & Direct Port Protection Tests")
class BookSecurityIntegrationTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Value("${app.internal.secret}")
    private String internalSecret;

    private String customerToken;
    private String adminToken;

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

    @BeforeEach
    void setUp() {
        customerToken = generateToken("alice.book@precisionauto.com", 11L, "CUSTOMER", 3600_000L);
        adminToken = generateToken("admin@precisionauto.com", 1L, "ADMIN", 3600_000L);

        if (customerRepository.findByEmail("alice.book@precisionauto.com").isEmpty()) {
            Customer c = new Customer();
            c.setName("Alice Book");
            c.setEmail("alice.book@precisionauto.com");
            c.setPhone("9999999999");
            c = customerRepository.save(c);

            Vehicle v = new Vehicle();
            v.setCustomer(c);
            v.setRegistrationNumber("KA09-SEC1");
            v.setMake("Honda");
            v.setModel("City");
            v.setYear(2023);
            vehicleRepository.save(v);
        }
    }

    @Test
    @DisplayName("Public bay and slot lookup endpoints succeed without JWT")
    void publicEndpointsSucceed() throws Exception {
        mockMvc.perform(get("/bookings/bays"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bayNumber").isNotEmpty());

        mockMvc.perform(get("/bookings/slots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slotId").isNotEmpty());
    }

    @Test
    @DisplayName("Direct port access with spoofed X-User-Role=ADMIN and no JWT returns 401")
    void spoofedHeadersRejectedWithoutJwt() throws Exception {
        mockMvc.perform(get("/bookings")
                        .header("X-User-Role", "ADMIN")
                        .header("X-User-Email", "admin@precisionauto.com"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    @DisplayName("Customer JWT with spoofed X-User-Role=ADMIN header cannot view all bookings (403)")
    void customerCannotAccessAdminBookings() throws Exception {
        mockMvc.perform(get("/bookings")
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    @DisplayName("Valid customer JWT retrieves own vehicles while admin JWT retrieves all bookings")
    void authorizedRequestsSucceed() throws Exception {
        mockMvc.perform(get("/vehicles")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].registrationNumber").value("KA09-SEC1"));

        mockMvc.perform(get("/bookings")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Internal endpoint requires ADMIN or valid X-Internal-Secret")
    void internalEndpointProtected() throws Exception {
        mockMvc.perform(get("/bookings/internal/9999")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/bookings/internal/9999")
                        .header("X-Internal-Secret", internalSecret))
                .andExpect(status().isNotFound());
    }
}
