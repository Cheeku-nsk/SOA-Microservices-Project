package com.klu.microservices.bill.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.microservices.bill.dto.GenerateInvoiceRequest;
import com.klu.microservices.bill.dto.UpdateInvoiceRequest;
import com.klu.microservices.bill.entity.Invoice;
import com.klu.microservices.bill.entity.enums.PaymentStatus;
import com.klu.microservices.bill.repository.InvoiceRepository;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Bill Service Security, CRUD & Direct Port Protection Tests")
class BillSecurityIntegrationTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Value("${app.internal.secret}")
    private String internalSecret;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private String customerToken;
    private String adminToken;
    private Invoice savedInvoice;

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
        invoiceRepository.deleteAll();
        customerToken = generateToken("cust.bill@precisionauto.com", 10L, "CUSTOMER", 3600_000L);
        adminToken = generateToken("admin@precisionauto.com", 1L, "ADMIN", 3600_000L);

        Invoice inv = new Invoice();
        inv.setInvoiceNumber("INV-20261128-9001");
        inv.setServiceRecordId(9001L);
        inv.setBookingId(9001L);
        inv.setCustomerEmail("cust.bill@precisionauto.com");
        inv.setCustomerName("Bill Customer");
        inv.setServiceType("General Maintenance");
        inv.setLaborCharges(new BigDecimal("75.00"));
        inv.setPartsCharges(new BigDecimal("45.00"));
        inv.setAdditionalCharges(BigDecimal.ZERO);
        inv.setSubtotal(new BigDecimal("120.00"));
        inv.setTaxPercentage(new BigDecimal("10.00"));
        inv.setTaxAmount(new BigDecimal("12.00"));
        inv.setTotalAmount(new BigDecimal("132.00"));
        inv.setPaymentStatus(PaymentStatus.ISSUED);
        inv.setGeneratedAt(LocalDateTime.now());
        savedInvoice = invoiceRepository.save(inv);
    }

    @Test
    @DisplayName("Direct port access without JWT returns 401 even with spoofed headers")
    void spoofedHeadersRejectedWithoutJwt() throws Exception {
        mockMvc.perform(get("/billing/admin/invoices")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    @DisplayName("Customer JWT with spoofed X-User-Role=ADMIN cannot view admin billing summary or generate invoices")
    void customerCannotEscalateRole() throws Exception {
        mockMvc.perform(get("/billing/admin/summary")
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isForbidden());

        GenerateInvoiceRequest req = new GenerateInvoiceRequest();
        req.setServiceRecordId(9002L);
        req.setBookingId(9002L);
        mockMvc.perform(post("/billing/internal/invoices/generate")
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Admin can list, update, and delete unpaid invoices; internal secret can generate invoices")
    void billingCrudWorkflow() throws Exception {
        mockMvc.perform(get("/billing/invoices")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].invoiceNumber").value("INV-20261128-9001"));

        UpdateInvoiceRequest update = new UpdateInvoiceRequest();
        update.setRemarks("Adjusted discount");
        update.setDiscount(new BigDecimal("20.00"));
        update.setPaymentStatus("PAID");

        mockMvc.perform(put("/billing/invoices/" + savedInvoice.getInvoiceId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.totalAmount").value(110.00));

        // Paid invoice cannot be deleted (409 Conflict)
        mockMvc.perform(delete("/billing/invoices/" + savedInvoice.getInvoiceId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Create new invoice via internal secret and delete it while ISSUED
        GenerateInvoiceRequest gen = new GenerateInvoiceRequest();
        gen.setServiceRecordId(9003L);
        gen.setBookingId(9003L);
        gen.setCustomerEmail("cust.bill@precisionauto.com");
        gen.setCustomerName("Bill Customer");
        gen.setVehicleRegistrationNumber("KA01-9003");
        gen.setVehicleMake("Toyota");
        gen.setServiceType("General Maintenance");

        String createdJson = mockMvc.perform(post("/billing/internal/invoices/generate")
                        .header("X-Internal-Secret", internalSecret)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(gen)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long createdId = objectMapper.readTree(createdJson).get("invoiceId").asLong();
        mockMvc.perform(delete("/billing/invoices/" + createdId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Invoice deleted successfully"));
    }
}
