package com.klu.microservices.record.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.microservices.record.dto.CreateRecordRequest;
import com.klu.microservices.record.dto.UpdateRecordRequest;
import com.klu.microservices.record.entity.ServiceRecord;
import com.klu.microservices.record.entity.enums.ServiceRecordStatus;
import com.klu.microservices.record.repository.ServiceRecordRepository;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Record Service Security, CRUD & Direct Port Protection Tests")
class RecordSecurityIntegrationTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ServiceRecordRepository recordRepository;

    @Value("${app.internal.secret}")
    private String internalSecret;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private String customerToken;
    private String techToken;
    private String adminToken;
    private ServiceRecord savedRecord;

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
        recordRepository.deleteAll();
        customerToken = generateToken("cust.rec@precisionauto.com", 10L, "CUSTOMER", 3600_000L);
        techToken = generateToken("tech.rec@precisionauto.com", 20L, "TECHNICIAN", 3600_000L);
        adminToken = generateToken("admin@precisionauto.com", 1L, "ADMIN", 3600_000L);

        ServiceRecord r = new ServiceRecord();
        r.setBookingId(500L);
        r.setVehicleId(50L);
        r.setServiceType("Brake Services");
        r.setDescription("Initial brake check");
        r.setCustomerEmail("cust.rec@precisionauto.com");
        r.setStatus(ServiceRecordStatus.PENDING);
        savedRecord = recordRepository.save(r);
    }

    @Test
    @DisplayName("Direct port access without JWT returns 401 even with spoofed headers")
    void spoofedHeadersRejectedWithoutJwt() throws Exception {
        mockMvc.perform(get("/records")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    @DisplayName("Customer JWT with spoofed X-User-Role=ADMIN cannot access technician or admin record queues")
    void customerCannotEscalateRole() throws Exception {
        mockMvc.perform(get("/records/technician")
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/records")
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Internal service secret can create record; Technician can update; Admin can delete non-completed record")
    void recordCrudWorkflow() throws Exception {
        CreateRecordRequest req = new CreateRecordRequest();
        req.setBookingId(501L);
        req.setVehicleId(51L);
        req.setServiceType("Engine Repair");
        req.setCustomerEmail("cust.rec@precisionauto.com");

        mockMvc.perform(post("/records")
                        .header("X-Internal-Secret", internalSecret)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingId").value(501));

        UpdateRecordRequest update = new UpdateRecordRequest();
        update.setDescription("Updated inspection notes");
        update.setTechnicianName("Tech Lead");

        mockMvc.perform(put("/records/" + savedRecord.getRecordId())
                        .header("Authorization", "Bearer " + techToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Updated inspection notes"));

        mockMvc.perform(delete("/records/" + savedRecord.getRecordId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Service record deleted successfully"));
    }
}
