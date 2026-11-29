package com.klu.microservices.record.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.microservices.record.dto.MaintenanceRecommendationRequest;
import com.klu.microservices.record.dto.MaintenanceRecommendationResponse;
import com.klu.microservices.record.security.JwtUtil;
import com.klu.microservices.record.service.SmartMaintenanceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SmartMaintenanceController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("SmartMaintenanceController MockMvc Tests")
class SmartMaintenanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SmartMaintenanceService maintenanceService;

    @MockitoBean
    private JwtUtil jwtUtil;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("POST /maintenance/recommendations returns 200 with cost estimate")
    void shouldReturnMaintenanceRecommendations() throws Exception {
        MaintenanceRecommendationResponse resp = new MaintenanceRecommendationResponse();
        resp.setVehicleId(1L);
        resp.setRegistrationNumber("KA01AB1234");
        resp.setGrandTotalEstimatedCost(new BigDecimal("302.50"));
        resp.setRecommendations(List.of());

        when(maintenanceService.generateRecommendations(any(), any(), any())).thenReturn(resp);

        MaintenanceRecommendationRequest req = new MaintenanceRecommendationRequest();
        req.setVehicleId(1L);
        req.setCurrentMileage(12000);

        mockMvc.perform(post("/maintenance/recommendations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Email", "cust@test.com")
                        .header("X-User-Role", "CUSTOMER")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(1))
                .andExpect(jsonPath("$.registrationNumber").value("KA01AB1234"))
                .andExpect(jsonPath("$.grandTotalEstimatedCost").value(302.50));
    }

    @Test
    @DisplayName("POST /maintenance/recommendations with missing vehicleId returns 400")
    void shouldRejectMissingVehicleId() throws Exception {
        mockMvc.perform(post("/maintenance/recommendations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /maintenance/rules returns configured intervals")
    void shouldReturnRules() throws Exception {
        when(maintenanceService.getConfiguredRules()).thenReturn(Map.of("evaluationMethod", "RULE_BASED_CONFIGURABLE_INTERVALS"));
        mockMvc.perform(get("/maintenance/rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluationMethod").value("RULE_BASED_CONFIGURABLE_INTERVALS"));
    }
}
