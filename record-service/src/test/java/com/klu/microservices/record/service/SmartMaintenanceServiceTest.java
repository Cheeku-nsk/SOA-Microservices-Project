package com.klu.microservices.record.service;

import com.klu.microservices.record.dto.MaintenanceItemDto;
import com.klu.microservices.record.dto.MaintenanceRecommendationRequest;
import com.klu.microservices.record.dto.MaintenanceRecommendationResponse;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SmartMaintenanceService Unit & Boundary Tests")
class SmartMaintenanceServiceTest {

    @Mock
    private ServiceRecordRepository recordRepository;

    @InjectMocks
    private SmartMaintenanceService maintenanceService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(maintenanceService, "vehicleServiceUrl", "http://localhost:2005/vehicles");
        ReflectionTestUtils.setField(maintenanceService, "billingPricingUrl", "http://localhost:2007/billing/pricing");
        ReflectionTestUtils.setField(maintenanceService, "internalSecret", "test-secret");
        ReflectionTestUtils.setField(maintenanceService, "oilIntervalKm", 5000);
        ReflectionTestUtils.setField(maintenanceService, "oilIntervalDays", 180);
        ReflectionTestUtils.setField(maintenanceService, "brakeIntervalKm", 15000);
        ReflectionTestUtils.setField(maintenanceService, "brakeIntervalDays", 365);
        ReflectionTestUtils.setField(maintenanceService, "tyreIntervalKm", 10000);
        ReflectionTestUtils.setField(maintenanceService, "tyreIntervalDays", 180);
        ReflectionTestUtils.setField(maintenanceService, "batteryIntervalKm", 20000);
        ReflectionTestUtils.setField(maintenanceService, "batteryIntervalDays", 365);
        ReflectionTestUtils.setField(maintenanceService, "airFilterIntervalKm", 12000);
        ReflectionTestUtils.setField(maintenanceService, "airFilterIntervalDays", 365);
        ReflectionTestUtils.setField(maintenanceService, "generalIntervalKm", 10000);
        ReflectionTestUtils.setField(maintenanceService, "generalIntervalDays", 180);
    }

    @Test
    @DisplayName("Should classify overdue oil, due tyre, and issue-matched brake as HIGH_PRIORITY/DUE with cost breakdown")
    void shouldGenerateRecommendationsAndEstimateCosts() {
        ServiceRecord prev = new ServiceRecord();
        prev.setRecordId(1L);
        prev.setVehicleId(10L);
        prev.setServiceType("General Maintenance");
        prev.setStatus(ServiceRecordStatus.COMPLETED);
        prev.setEndTime(LocalDateTime.now().minusDays(90));

        when(recordRepository.findByVehicleIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(prev));

        MaintenanceRecommendationRequest req = new MaintenanceRecommendationRequest();
        req.setVehicleId(10L);
        req.setCurrentMileage(16000);
        req.setPreviousServiceMileage(10000); // delta = 6000 km -> oil (5000*1.2=6000) HIGH_PRIORITY
        req.setVehicleType("SUV");
        req.setVehicleModel("Toyota Fortuner");
        req.setReportedIssues("Brake squeak when stopping");

        MaintenanceRecommendationResponse res = maintenanceService.generateRecommendations(req, "cust@test.com", "CUSTOMER");

        assertThat(res.getEvaluationMethod()).isEqualTo("RULE_BASED_CONFIGURABLE_INTERVALS");
        assertThat(res.getCostType()).isEqualTo("ESTIMATED_COST");
        assertThat(res.getCostDisclaimer()).contains("Estimated cost only");
        assertThat(res.getRecommendations()).hasSize(6);
        assertThat(res.getPreviousMaintenanceHistory()).hasSize(1);

        MaintenanceItemDto brake = res.getRecommendations().stream()
                .filter(r -> r.getTaskName().equals("Brake Inspection")).findFirst().orElseThrow();
        assertThat(brake.getPriority()).isEqualTo("HIGH_PRIORITY");
        assertThat(brake.getReason()).contains("Customer-reported issue");

        MaintenanceItemDto oil = res.getRecommendations().stream()
                .filter(r -> r.getTaskName().equals("Engine Oil Replacement")).findFirst().orElseThrow();
        assertThat(oil.getPriority()).isEqualTo("HIGH_PRIORITY");

        assertThat(res.getGrandTotalEstimatedCost()).isGreaterThan(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Boundary: exactly 80% of interval triggers UPCOMING and 100% triggers DUE")
    void shouldClassifyBoundaryIntervalsCorrectly() {
        when(recordRepository.findByVehicleIdOrderByCreatedAtDesc(20L)).thenReturn(List.of());

        MaintenanceRecommendationRequest req = new MaintenanceRecommendationRequest();
        req.setVehicleId(20L);
        req.setCurrentMileage(4000); // 4000 / 5000 = 0.80 -> UPCOMING for Oil
        req.setPreviousServiceMileage(0);
        req.setLastServiceDate(LocalDate.now().minusDays(10));

        MaintenanceRecommendationResponse res = maintenanceService.generateRecommendations(req, "cust@test.com", "CUSTOMER");
        MaintenanceItemDto oil = res.getRecommendations().stream()
                .filter(r -> r.getTaskName().equals("Engine Oil Replacement")).findFirst().orElseThrow();
        assertThat(oil.getPriority()).isEqualTo("UPCOMING");

        req.setCurrentMileage(5000); // 5000 / 5000 = 1.00 -> DUE for Oil
        MaintenanceRecommendationResponse resDue = maintenanceService.generateRecommendations(req, "cust@test.com", "CUSTOMER");
        MaintenanceItemDto oilDue = resDue.getRecommendations().stream()
                .filter(r -> r.getTaskName().equals("Engine Oil Replacement")).findFirst().orElseThrow();
        assertThat(oilDue.getPriority()).isEqualTo("DUE");
    }

    @Test
    @DisplayName("Negative: null vehicleId, negative mileage, and previousMileage > currentMileage throw IllegalArgumentException")
    void shouldRejectInvalidMaintenanceInputs() {
        MaintenanceRecommendationRequest nullVeh = new MaintenanceRecommendationRequest();
        assertThatThrownBy(() -> maintenanceService.generateRecommendations(nullVeh, "c@t.com", "CUSTOMER"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Vehicle ID is required");

        MaintenanceRecommendationRequest negMileage = new MaintenanceRecommendationRequest();
        negMileage.setVehicleId(1L);
        negMileage.setCurrentMileage(-50);
        assertThatThrownBy(() -> maintenanceService.generateRecommendations(negMileage, "c@t.com", "CUSTOMER"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cannot be negative");

        MaintenanceRecommendationRequest invalidDelta = new MaintenanceRecommendationRequest();
        invalidDelta.setVehicleId(1L);
        invalidDelta.setCurrentMileage(5000);
        invalidDelta.setPreviousServiceMileage(8000);
        assertThatThrownBy(() -> maintenanceService.generateRecommendations(invalidDelta, "c@t.com", "CUSTOMER"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cannot exceed current mileage");
    }

    @Test
    @DisplayName("Should return configured maintenance interval rules")
    void shouldReturnConfiguredRules() {
        Map<String, Object> rules = maintenanceService.getConfiguredRules();
        assertThat(rules).containsKeys("evaluationMethod", "engineOil", "brakeInspection", "tyreInspection");
    }
}
