package com.klu.microservices.record.service;

import com.klu.microservices.record.dto.CreateRecordRequest;
import com.klu.microservices.record.dto.RecordResponse;
import com.klu.microservices.record.dto.UpdateRecordStatusRequest;
import com.klu.microservices.record.entity.ServiceRecord;
import com.klu.microservices.record.entity.enums.ServiceRecordStatus;
import com.klu.microservices.record.repository.ServiceRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ServiceRecordService Unit Tests (JUnit 5 + AssertJ)")
class ServiceRecordServiceTest {

    @Mock
    private ServiceRecordRepository recordRepository;

    @InjectMocks
    private ServiceRecordService serviceRecordService;

    private ServiceRecord pendingRecord;

    @BeforeEach
    void setUp() {
        pendingRecord = new ServiceRecord();
        pendingRecord.setRecordId(1L);
        pendingRecord.setBookingId(10L);
        pendingRecord.setVehicleId(20L);
        pendingRecord.setServiceType("Oil & Fluid Service");
        pendingRecord.setCustomerEmail("alice@example.com");
        pendingRecord.setStatus(ServiceRecordStatus.PENDING);
    }

    @Test
    @DisplayName("Creates service record idempotently when booking record already exists")
    void createRecordIdempotent() {
        CreateRecordRequest req = new CreateRecordRequest();
        req.setBookingId(10L);
        req.setVehicleId(20L);

        when(recordRepository.findByBookingId(10L)).thenReturn(Optional.of(pendingRecord));

        RecordResponse res = serviceRecordService.createRecord(req);

        assertThat(res.getRecordId()).isEqualTo(1L);
        assertThat(res.getStatus()).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Rejects direct PENDING to COMPLETED jump")
    void rejectsPendingToCompletedJump() {
        UpdateRecordStatusRequest req = new UpdateRecordStatusRequest();
        req.setStatus("COMPLETED");
        req.setRemarks("Skipped step");

        when(recordRepository.findById(1L)).thenReturn(Optional.of(pendingRecord));

        assertThatThrownBy(() -> serviceRecordService.updateStatus(1L, req, "tech@example.com", 5L, "TECHNICIAN"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("IN_PROGRESS");
    }

    @Test
    @DisplayName("Requires technician remarks when marking IN_PROGRESS record COMPLETED")
    void requiresRemarksOnCompletion() {
        pendingRecord.setStatus(ServiceRecordStatus.IN_PROGRESS);
        UpdateRecordStatusRequest req = new UpdateRecordStatusRequest();
        req.setStatus("COMPLETED");
        req.setRemarks("   ");

        when(recordRepository.findById(1L)).thenReturn(Optional.of(pendingRecord));

        assertThatThrownBy(() -> serviceRecordService.updateStatus(1L, req, "tech@example.com", 5L, "TECHNICIAN"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("remarks/findings are required");
    }

    @Test
    @DisplayName("Transitions PENDING to IN_PROGRESS and assigns technician details")
    void transitionsPendingToInProgress() {
        UpdateRecordStatusRequest req = new UpdateRecordStatusRequest();
        req.setStatus("IN_PROGRESS");
        req.setTechnicianName("Marcus Vance");

        when(recordRepository.findById(1L)).thenReturn(Optional.of(pendingRecord));
        when(recordRepository.save(any(ServiceRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        RecordResponse res = serviceRecordService.updateStatus(1L, req, "tech@example.com", 5L, "TECHNICIAN");

        assertThat(res.getStatus()).isEqualTo("IN_PROGRESS");
        assertThat(res.getTechnicianName()).isEqualTo("Marcus Vance");
        assertThat(res.getStartTime()).isNotNull();
    }

    @Test
    @DisplayName("Completes IN_PROGRESS record with remarks and sets endTime")
    void completesInProgressRecord() {
        pendingRecord.setStatus(ServiceRecordStatus.IN_PROGRESS);
        UpdateRecordStatusRequest req = new UpdateRecordStatusRequest();
        req.setStatus("COMPLETED");
        req.setRemarks("Replaced oil filter and verified pressure.");

        when(recordRepository.findById(1L)).thenReturn(Optional.of(pendingRecord));
        when(recordRepository.save(any(ServiceRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        RecordResponse res = serviceRecordService.updateStatus(1L, req, "tech@example.com", 5L, "TECHNICIAN");

        assertThat(res.getStatus()).isEqualTo("COMPLETED");
        assertThat(res.getEndTime()).isNotNull();
        assertThat(res.getRemarks()).contains("Replaced oil filter");
    }

    @Test
    @DisplayName("Updates and deletes pending service records according to role rules")
    void updateAndDeleteRecord() {
        com.klu.microservices.record.dto.UpdateRecordRequest update = new com.klu.microservices.record.dto.UpdateRecordRequest();
        update.setDescription("Updated job notes");
        update.setTechnicianName("Lead Tech");

        when(recordRepository.findById(1L)).thenReturn(Optional.of(pendingRecord));
        when(recordRepository.save(any(ServiceRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        RecordResponse res = serviceRecordService.updateRecord(1L, update, "TECHNICIAN");
        assertThat(res.getDescription()).isEqualTo("Updated job notes");

        serviceRecordService.deleteRecord(1L, "ADMIN");
        org.mockito.Mockito.verify(recordRepository).delete(pendingRecord);
    }

    @Test
    @DisplayName("Retrieves records by customer, technician, all, and ID with authorization checks")
    void queryAndAuthorizationChecks() {
        when(recordRepository.findByCustomerEmailOrderByCreatedAtDesc("alice@example.com"))
                .thenReturn(java.util.List.of(pendingRecord));
        when(recordRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(java.util.List.of(pendingRecord));
        when(recordRepository.findById(1L)).thenReturn(Optional.of(pendingRecord));

        assertThat(serviceRecordService.getRecordsForCustomer("alice@example.com")).hasSize(1);
        assertThat(serviceRecordService.getRecordsForTechnician("tech@example.com", 5L)).hasSize(1);
        assertThat(serviceRecordService.getAllRecords()).hasSize(1);
        assertThat(serviceRecordService.getRecordById(1L, "alice@example.com", "CUSTOMER").getRecordId()).isEqualTo(1L);

        assertThatThrownBy(() -> serviceRecordService.getRecordById(1L, "other@example.com", "CUSTOMER"))
                .isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> serviceRecordService.reconcileInvoice(1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not marked COMPLETED");
    }
}
