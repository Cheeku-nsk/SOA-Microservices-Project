package com.klu.microservices.book.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.microservices.book.dto.VehicleRequest;
import com.klu.microservices.book.dto.VehicleResponse;
import com.klu.microservices.book.exception.GlobalExceptionHandler;
import com.klu.microservices.book.service.VehicleService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("VehicleController Full CRUD & Error Handling Tests")
class VehicleControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private VehicleService vehicleService;

    @BeforeEach
    void setUp() {
        VehicleController controller = new VehicleController();
        ReflectionTestUtils.setField(controller, "vehicleService", vehicleService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /vehicles returns customer vehicles and rejects missing identity")
    void getMyVehicles() throws Exception {
        mockMvc.perform(get("/vehicles")).andExpect(status().isUnauthorized());

        VehicleResponse v = new VehicleResponse();
        v.setVehicleId(1L);
        v.setRegistrationNumber("KA01-AB1234");
        when(vehicleService.getVehiclesForCustomer("alice@example.com")).thenReturn(List.of(v));

        mockMvc.perform(get("/vehicles").header("X-User-Email", "alice@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].registrationNumber").value("KA01-AB1234"));
    }

    @Test
    @DisplayName("GET /vehicles/{id} enforces ownership and handles not found")
    void getVehicleById() throws Exception {
        VehicleResponse v = new VehicleResponse();
        v.setVehicleId(1L);
        v.setRegistrationNumber("KA01-AB1234");
        when(vehicleService.getVehicleById(1L, "alice@example.com", "CUSTOMER")).thenReturn(v);
        when(vehicleService.getVehicleById(2L, "eve@example.com", "CUSTOMER"))
                .thenThrow(new SecurityException("Forbidden"));
        when(vehicleService.getVehicleById(99L, "alice@example.com", "CUSTOMER"))
                .thenThrow(new IllegalArgumentException("Vehicle not found"));

        mockMvc.perform(get("/vehicles/1")
                        .header("X-User-Email", "alice@example.com")
                        .header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(1));

        mockMvc.perform(get("/vehicles/2")
                        .header("X-User-Email", "eve@example.com")
                        .header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/vehicles/99")
                        .header("X-User-Email", "alice@example.com")
                        .header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /vehicles, PUT /vehicles/{id}, DELETE /vehicles/{id} full CRUD")
    void vehicleCreateUpdateDelete() throws Exception {
        VehicleRequest req = new VehicleRequest();
        req.setRegistrationNumber("KA01-AB1234");
        req.setMake("Toyota");
        req.setModel("Camry");
        req.setYear(2024);

        VehicleResponse res = new VehicleResponse();
        res.setVehicleId(10L);
        res.setRegistrationNumber("KA01-AB1234");
        res.setMake("Toyota");

        when(vehicleService.addVehicle(any(), eq("alice@example.com"), isNull())).thenReturn(res);
        when(vehicleService.updateVehicle(eq(10L), any(), eq("alice@example.com"))).thenReturn(res);
        doNothing().when(vehicleService).deleteVehicle(10L, "alice@example.com");

        mockMvc.perform(post("/vehicles")
                        .header("X-User-Email", "alice@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vehicleId").value(10));

        mockMvc.perform(put("/vehicles/10")
                        .header("X-User-Email", "alice@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/vehicles/10")
                        .header("X-User-Email", "alice@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(10));

        doThrow(new IllegalStateException("Cannot delete vehicle")).when(vehicleService).deleteVehicle(11L, "alice@example.com");
        mockMvc.perform(delete("/vehicles/11")
                        .header("X-User-Email", "alice@example.com"))
                .andExpect(status().isConflict());
    }
}
