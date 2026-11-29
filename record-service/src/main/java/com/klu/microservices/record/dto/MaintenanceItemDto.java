package com.klu.microservices.record.dto;

import java.math.BigDecimal;

public class MaintenanceItemDto {
    private String taskName;
    private String bookableServiceType;
    private String priority; // NORMAL, UPCOMING, DUE, HIGH_PRIORITY
    private String reason;
    private Integer configuredIntervalKm;
    private Integer configuredIntervalDays;
    private BigDecimal serviceCharge;
    private BigDecimal estimatedPartsCost;
    private BigDecimal laborCharges;
    private BigDecimal taxAmount;
    private BigDecimal totalEstimatedCost;

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getBookableServiceType() { return bookableServiceType; }
    public void setBookableServiceType(String bookableServiceType) { this.bookableServiceType = bookableServiceType; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public Integer getConfiguredIntervalKm() { return configuredIntervalKm; }
    public void setConfiguredIntervalKm(Integer configuredIntervalKm) { this.configuredIntervalKm = configuredIntervalKm; }

    public Integer getConfiguredIntervalDays() { return configuredIntervalDays; }
    public void setConfiguredIntervalDays(Integer configuredIntervalDays) { this.configuredIntervalDays = configuredIntervalDays; }

    public BigDecimal getServiceCharge() { return serviceCharge; }
    public void setServiceCharge(BigDecimal serviceCharge) { this.serviceCharge = serviceCharge; }

    public BigDecimal getEstimatedPartsCost() { return estimatedPartsCost; }
    public void setEstimatedPartsCost(BigDecimal estimatedPartsCost) { this.estimatedPartsCost = estimatedPartsCost; }

    public BigDecimal getLaborCharges() { return laborCharges; }
    public void setLaborCharges(BigDecimal laborCharges) { this.laborCharges = laborCharges; }

    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }

    public BigDecimal getTotalEstimatedCost() { return totalEstimatedCost; }
    public void setTotalEstimatedCost(BigDecimal totalEstimatedCost) { this.totalEstimatedCost = totalEstimatedCost; }
}
