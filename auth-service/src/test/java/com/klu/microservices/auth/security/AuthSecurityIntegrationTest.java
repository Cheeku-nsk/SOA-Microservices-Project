package com.klu.microservices.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.microservices.auth.dto.AdminUpdateUserRequest;
import com.klu.microservices.auth.dto.RegisterRequest;
import com.klu.microservices.auth.dto.UpdateProfileRequest;
import com.klu.microservices.auth.entity.ApprovalStatus;
import com.klu.microservices.auth.entity.Role;
import com.klu.microservices.auth.entity.User;
import com.klu.microservices.auth.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Auth Service Security, Profile & Admin User CRUD Integration Tests")
class AuthSecurityIntegrationTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private User customer;
    private User admin;
    private String customerToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();

        customer = new User();
        customer.setName("Alice Customer");
        customer.setEmail("alice.sec@precisionauto.com");
        customer.setPassword(passwordEncoder.encode("Secret@123"));
        customer.setRole(Role.CUSTOMER);
        customer.setStatus(ApprovalStatus.APPROVED);
        customer = userRepository.save(customer);

        admin = new User();
        admin.setName("Root Admin");
        admin.setEmail("admin.sec@precisionauto.com");
        admin.setPassword(passwordEncoder.encode("Admin@123"));
        admin.setRole(Role.ADMIN);
        admin.setStatus(ApprovalStatus.APPROVED);
        admin = userRepository.save(admin);

        customerToken = jwtUtil.generateToken(customer.getEmail(), customer.getId(), "CUSTOMER");
        adminToken = jwtUtil.generateToken(admin.getEmail(), admin.getId(), "ADMIN");
    }

    @Test
    @DisplayName("Actuator health endpoint is UP")
    void actuatorHealthUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("Direct port bypass with spoofed X-User-Role header without JWT is rejected with 401")
    void spoofedHeaderWithoutJwtRejected() throws Exception {
        mockMvc.perform(get("/auth/users")
                        .header("X-User-Role", "ADMIN")
                        .header("X-User-Email", "admin.sec@precisionauto.com"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    @DisplayName("Expired JWT is rejected with 401")
    void expiredJwtRejected() throws Exception {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET));
        String expired = Jwts.builder()
                .subject(customer.getEmail())
                .claim("userId", customer.getId())
                .claim("role", "CUSTOMER")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(key)
                .compact();

        mockMvc.perform(get("/auth/profile")
                        .header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("JWT token has expired"));
    }

    @Test
    @DisplayName("Customer JWT with spoofed X-User-Role=ADMIN header cannot access admin endpoints (403)")
    void customerCannotEscalateWithSpoofedHeader() throws Exception {
        mockMvc.perform(get("/auth/users")
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    @DisplayName("Authenticated user can retrieve and update own profile without exposing password")
    void profileGetAndUpdate() throws Exception {
        mockMvc.perform(get("/auth/profile")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(customer.getEmail()))
                .andExpect(jsonPath("$.name").value("Alice Customer"))
                .andExpect(content().string(not(containsString("password"))));

        UpdateProfileRequest updateReq = new UpdateProfileRequest();
        updateReq.setName("Alice Updated");
        updateReq.setNewPassword("NewSecret@123");

        mockMvc.perform(put("/auth/profile")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    @DisplayName("Admin can perform full user CRUD on /auth/users")
    void adminUserCrud() throws Exception {
        mockMvc.perform(get("/auth/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").isNotEmpty());

        mockMvc.perform(get("/auth/users/" + customer.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(customer.getEmail()));

        AdminUpdateUserRequest update = new AdminUpdateUserRequest();
        update.setName("Alice Admin-Edited");
        update.setStatus("APPROVED");

        mockMvc.perform(put("/auth/users/" + customer.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Admin-Edited"));

        mockMvc.perform(delete("/auth/users/" + customer.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User deleted successfully"));
    }

    @Test
    @DisplayName("Duplicate email registration returns 400 Bad Request")
    void duplicateRegistrationRejected() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setName("Duplicate");
        req.setEmail(customer.getEmail());
        req.setPassword("Secret@123");
        req.setRole("CUSTOMER");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Registration Failed"));
    }
}
