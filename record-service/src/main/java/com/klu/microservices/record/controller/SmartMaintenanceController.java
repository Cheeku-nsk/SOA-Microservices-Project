package com.klu.microservices.record.controller;

import com.klu.microservices.record.dto.MaintenanceRecommendationRequest;
import com.klu.microservices.record.dto.MaintenanceRecommendationResponse;
import com.klu.microservices.record.service.SmartMaintenanceService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/maintenance")
public class SmartMaintenanceController {

    @Autowired
    private SmartMaintenanceService maintenanceService;

    @PostMapping("/recommendations")
    public ResponseEntity<MaintenanceRecommendationResponse> evaluateMaintenance(
            @Valid @RequestBody MaintenanceRecommendationRequest request,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        return ResponseEntity.ok(maintenanceService.generateRecommendations(request, userEmail, userRole));
    }

    @GetMapping("/vehicle/{vehicleId}")
    public ResponseEntity<MaintenanceRecommendationResponse> getRecommendationsForVehicle(
            @PathVariable Long vehicleId,
            @RequestParam(value = "currentMileage", required = false) Integer currentMileage,
            @RequestParam(value = "previousServiceMileage", required = false) Integer previousServiceMileage,
            @RequestParam(value = "reportedIssues", required = false) String reportedIssues,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        MaintenanceRecommendationRequest req = new MaintenanceRecommendationRequest();
        req.setVehicleId(vehicleId);
        req.setCurrentMileage(currentMileage);
        req.setPreviousServiceMileage(previousServiceMileage);
        req.setReportedIssues(reportedIssues);
        return ResponseEntity.ok(maintenanceService.generateRecommendations(req, userEmail, userRole));
    }

    @GetMapping("/rules")
    public ResponseEntity<Map<String, Object>> getConfiguredRules() {
        return ResponseEntity.ok(maintenanceService.getConfiguredRules());
    }
}
