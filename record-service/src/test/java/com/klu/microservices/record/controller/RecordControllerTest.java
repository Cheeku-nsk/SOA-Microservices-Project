package com.klu.microservices.record.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.microservices.record.dto.RecordResponse;
import com.klu.microservices.record.dto.UpdateRecordStatusRequest;
import com.klu.microservices.record.exception.GlobalExceptionHandler;
import com.klu.microservices.record.service.ServiceRecordService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecordController Contract & Authorization Tests")
class RecordControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private ServiceRecordService recordService;

    @BeforeEach
    void setUp() {
        RecordController controller = new RecordController();
        ReflectionTestUtils.setField(controller, "recordService", recordService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /records/technician forbids CUSTOMER role")
    void technicianQueueForbidsCustomer() throws Exception {
        mockMvc.perform(get("/records/technician")
                        .header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    @DisplayName("GET /records/technician returns work orders for TECHNICIAN")
    void technicianQueueReturnsRecords() throws Exception {
        RecordResponse r = new RecordResponse();
        r.setRecordId(1L);
        r.setStatus("PENDING");
        when(recordService.getRecordsForTechnician("tech@example.com", 5L)).thenReturn(List.of(r));

        mockMvc.perform(get("/records/technician")
                        .header("X-User-Email", "tech@example.com")
                        .header("X-User-Id", "5")
                        .header("X-User-Role", "TECHNICIAN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].recordId").value(1L));
    }

    @Test
    @DisplayName("PUT /records/{id}/status returns 400 on invalid lifecycle transition")
    void updateStatusInvalidTransition() throws Exception {
        UpdateRecordStatusRequest req = new UpdateRecordStatusRequest();
        req.setStatus("COMPLETED");
        when(recordService.updateStatus(eq(1L), any(), eq("tech@example.com"), eq(5L), eq("TECHNICIAN")))
                .thenThrow(new IllegalStateException("A pending job must be moved to IN_PROGRESS before it can be completed"));

        mockMvc.perform(put("/records/1/status")
                        .header("X-User-Email", "tech@example.com")
                        .header("X-User-Id", "5")
                        .header("X-User-Role", "TECHNICIAN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Status Transition"));
    }

    @Test
    @DisplayName("POST /records/{id}/reconcile-invoice requires ADMIN role")
    void reconcileInvoiceRequiresAdmin() throws Exception {
        mockMvc.perform(post("/records/1/reconcile-invoice")
                        .header("X-User-Role", "TECHNICIAN"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Full CRUD and reconciliation endpoints handle valid and invalid inputs")
    void recordCrudAndReconcileEndpoints() throws Exception {
        RecordResponse r = new RecordResponse();
        r.setRecordId(1L);
        r.setBookingId(10L);
        r.setStatus("PENDING");

        when(recordService.createRecord(any())).thenReturn(r);
        when(recordService.getRecordsForCustomer("alice@example.com")).thenReturn(List.of(r));
        when(recordService.getAllRecords()).thenReturn(List.of(r));
        when(recordService.getRecordById(1L, "alice@example.com", "CUSTOMER")).thenReturn(r);
        when(recordService.updateRecord(eq(1L), any(), eq("TECHNICIAN"))).thenReturn(r);
        when(recordService.reconcileInvoice(1L)).thenReturn(true);

        mockMvc.perform(post("/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":10,\"vehicleId\":20}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Malformed Request"));
        mockMvc.perform(get("/records/customer").header("X-User-Email", "alice@example.com"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/records/customer")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/records").header("X-User-Role", "ADMIN")).andExpect(status().isOk());
        mockMvc.perform(get("/records").header("X-User-Role", "CUSTOMER")).andExpect(status().isForbidden());
        mockMvc.perform(get("/records/1").header("X-User-Email", "alice@example.com").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/records/1")
                        .header("X-User-Role", "TECHNICIAN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Checkup\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/records/1/reconcile-invoice").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/records/1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
    }
}
