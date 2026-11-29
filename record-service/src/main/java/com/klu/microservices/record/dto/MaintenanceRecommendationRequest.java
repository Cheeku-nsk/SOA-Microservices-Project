package com.klu.microservices.record.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public class MaintenanceRecommendationRequest {

    @NotNull(message = "Vehicle ID is required")
    private Long vehicleId;

    @Min(value = 0, message = "Current mileage cannot be negative")
    private Integer currentMileage;

    @Min(value = 0, message = "Previous service mileage cannot be negative")
    private Integer previousServiceMileage;

    private LocalDate lastServiceDate;
    private String vehicleType;
    private String vehicleModel;
    private String reportedIssues;

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public Integer getCurrentMileage() { return currentMileage; }
    public void setCurrentMileage(Integer currentMileage) { this.currentMileage = currentMileage; }

    public Integer getPreviousServiceMileage() { return previousServiceMileage; }
    public void setPreviousServiceMileage(Integer previousServiceMileage) { this.previousServiceMileage = previousServiceMileage; }

    public LocalDate getLastServiceDate() { return lastServiceDate; }
    public void setLastServiceDate(LocalDate lastServiceDate) { this.lastServiceDate = lastServiceDate; }

    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }

    public String getVehicleModel() { return vehicleModel; }
    public void setVehicleModel(String vehicleModel) { this.vehicleModel = vehicleModel; }

    public String getReportedIssues() { return reportedIssues; }
    public void setReportedIssues(String reportedIssues) { this.reportedIssues = reportedIssues; }
}
