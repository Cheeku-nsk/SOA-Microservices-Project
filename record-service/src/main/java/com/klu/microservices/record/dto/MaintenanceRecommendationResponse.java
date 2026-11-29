package com.klu.microservices.record.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class MaintenanceRecommendationResponse {
    private Long vehicleId;
    private String registrationNumber;
    private String vehicleType;
    private String vehicleModel;
    private Integer currentMileage;
    private Integer previousServiceMileage;
    private LocalDate lastServiceDate;
    private String reportedIssues;
    private String evaluationMethod = "RULE_BASED_CONFIGURABLE_INTERVALS";
    private String costType = "ESTIMATED_COST";
    private String costDisclaimer = "Estimated cost only (based on configurable service/parts/labor rates and 10% tax). Final invoice is generated upon service completion.";
    private BigDecimal totalEstimatedServiceCharges;
    private BigDecimal totalEstimatedPartsCost;
    private BigDecimal totalEstimatedLaborCharges;
    private BigDecimal totalEstimatedTax;
    private BigDecimal grandTotalEstimatedCost;
    private List<MaintenanceItemDto> recommendations;
    private List<RecordResponse> previousMaintenanceHistory;

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }

    public String getVehicleModel() { return vehicleModel; }
    public void setVehicleModel(String vehicleModel) { this.vehicleModel = vehicleModel; }

    public Integer getCurrentMileage() { return currentMileage; }
    public void setCurrentMileage(Integer currentMileage) { this.currentMileage = currentMileage; }

    public Integer getPreviousServiceMileage() { return previousServiceMileage; }
    public void setPreviousServiceMileage(Integer previousServiceMileage) { this.previousServiceMileage = previousServiceMileage; }

    public LocalDate getLastServiceDate() { return lastServiceDate; }
    public void setLastServiceDate(LocalDate lastServiceDate) { this.lastServiceDate = lastServiceDate; }

    public String getReportedIssues() { return reportedIssues; }
    public void setReportedIssues(String reportedIssues) { this.reportedIssues = reportedIssues; }

    public String getEvaluationMethod() { return evaluationMethod; }
    public void setEvaluationMethod(String evaluationMethod) { this.evaluationMethod = evaluationMethod; }

    public String getCostType() { return costType; }
    public void setCostType(String costType) { this.costType = costType; }

    public String getCostDisclaimer() { return costDisclaimer; }
    public void setCostDisclaimer(String costDisclaimer) { this.costDisclaimer = costDisclaimer; }

    public BigDecimal getTotalEstimatedServiceCharges() { return totalEstimatedServiceCharges; }
    public void setTotalEstimatedServiceCharges(BigDecimal totalEstimatedServiceCharges) { this.totalEstimatedServiceCharges = totalEstimatedServiceCharges; }

    public BigDecimal getTotalEstimatedPartsCost() { return totalEstimatedPartsCost; }
    public void setTotalEstimatedPartsCost(BigDecimal totalEstimatedPartsCost) { this.totalEstimatedPartsCost = totalEstimatedPartsCost; }

    public BigDecimal getTotalEstimatedLaborCharges() { return totalEstimatedLaborCharges; }
    public void setTotalEstimatedLaborCharges(BigDecimal totalEstimatedLaborCharges) { this.totalEstimatedLaborCharges = totalEstimatedLaborCharges; }

    public BigDecimal getTotalEstimatedTax() { return totalEstimatedTax; }
    public void setTotalEstimatedTax(BigDecimal totalEstimatedTax) { this.totalEstimatedTax = totalEstimatedTax; }

    public BigDecimal getGrandTotalEstimatedCost() { return grandTotalEstimatedCost; }
    public void setGrandTotalEstimatedCost(BigDecimal grandTotalEstimatedCost) { this.grandTotalEstimatedCost = grandTotalEstimatedCost; }

    public List<MaintenanceItemDto> getRecommendations() { return recommendations; }
    public void setRecommendations(List<MaintenanceItemDto> recommendations) { this.recommendations = recommendations; }

    public List<RecordResponse> getPreviousMaintenanceHistory() { return previousMaintenanceHistory; }
    public void setPreviousMaintenanceHistory(List<RecordResponse> previousMaintenanceHistory) { this.previousMaintenanceHistory = previousMaintenanceHistory; }
}
