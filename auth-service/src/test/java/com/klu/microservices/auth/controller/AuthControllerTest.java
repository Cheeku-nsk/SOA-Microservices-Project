package com.klu.microservices.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.microservices.auth.dto.AuthResponse;
import com.klu.microservices.auth.dto.LoginRequest;
import com.klu.microservices.auth.dto.RegisterRequest;
import com.klu.microservices.auth.dto.UserResponse;
import com.klu.microservices.auth.entity.ApprovalStatus;
import com.klu.microservices.auth.entity.Role;
import com.klu.microservices.auth.exception.GlobalExceptionHandler;
import com.klu.microservices.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController Contract & Validation Tests")
class AuthControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AuthService authService;

    @BeforeEach
    void setUp() {
        AuthController controller = new AuthController();
        ReflectionTestUtils.setField(controller, "authService", authService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /auth/register rejects invalid DTO via GlobalExceptionHandler")
    void registerValidationFailure() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setName("");
        req.setEmail("invalid-email");
        req.setPassword("123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.details").isMap());
    }

    @Test
    @DisplayName("POST /auth/login returns 200 with JWT token for valid credentials")
    void loginSuccess() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail("alice@example.com");
        req.setPassword("Secret@123");
        req.setRole("CUSTOMER");

        when(authService.login(any(LoginRequest.class))).thenReturn(
                new AuthResponse("jwt-token-value", 1L, "Alice", "alice@example.com", "CUSTOMER", "APPROVED", "Login successful")
        );

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-value"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    @DisplayName("GET /auth/technicians enforces ADMIN role")
    void technicianListRoleProtection() throws Exception {
        mockMvc.perform(get("/auth/technicians")
                        .header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));

        UserResponse tech = new UserResponse();
        tech.setId(2L);
        tech.setName("Bob Tech");
        tech.setEmail("bob@example.com");
        tech.setRole(Role.TECHNICIAN);
        tech.setStatus(ApprovalStatus.APPROVED);
        when(authService.getAllTechnicians()).thenReturn(List.of(tech));

        mockMvc.perform(get("/auth/technicians")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("bob@example.com"));
    }

    @Test
    @DisplayName("Malformed JSON returns 400 and admin approval/rejection endpoints work")
    void malformedJsonAndApprovalEndpoints() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Malformed Request"));

        UserResponse tech = new UserResponse(2L, "Bob Tech", "bob@example.com", Role.TECHNICIAN, ApprovalStatus.APPROVED);
        when(authService.getPendingTechnicians()).thenReturn(List.of(tech));
        when(authService.approveTechnician(2L)).thenReturn(tech);
        when(authService.rejectTechnician(2L)).thenReturn(tech);

        mockMvc.perform(get("/auth/technicians/pending").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/auth/technicians/2/approve")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/auth/technicians/2/reject")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
    }
}
