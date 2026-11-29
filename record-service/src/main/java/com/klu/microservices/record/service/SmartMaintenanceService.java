package com.klu.microservices.record.service;

import com.klu.microservices.record.dto.MaintenanceItemDto;
import com.klu.microservices.record.dto.MaintenanceRecommendationRequest;
import com.klu.microservices.record.dto.MaintenanceRecommendationResponse;
import com.klu.microservices.record.dto.RecordResponse;
import com.klu.microservices.record.entity.ServiceRecord;
import com.klu.microservices.record.entity.enums.ServiceRecordStatus;
import com.klu.microservices.record.repository.ServiceRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Rule-based Smart Vehicle Maintenance Recommendation & Cost Estimation Service.
 * Evaluates vehicle mileage, service history, elapsed days, and reported issues
 * against configurable maintenance intervals and billing service rate cards.
 */
@Service
public class SmartMaintenanceService {

    private static final Logger log = LoggerFactory.getLogger(SmartMaintenanceService.class);

    @Autowired
    private ServiceRecordRepository recordRepository;

    @Autowired(required = false)
    private RestTemplate restTemplate;

    private final RestTemplate fallbackRestTemplate = new RestTemplate();

    @Value("${vehicle.service.url:http://book-service/vehicles}")
    private String vehicleServiceUrl;

    @Value("${billing.pricing.url:http://bill-service/billing/pricing}")
    private String billingPricingUrl;

    @Value("${app.internal.secret:PrecisionAutoInternalSvcSecret2026!}")
    private String internalSecret;

    // Configurable maintenance intervals (admin/manufacturer-defined via properties)
    @Value("${maintenance.rules.oil-km:5000}")
    private int oilIntervalKm;
    @Value("${maintenance.rules.oil-days:180}")
    private int oilIntervalDays;
    @Value("${maintenance.rules.brake-km:15000}")
    private int brakeIntervalKm;
    @Value("${maintenance.rules.brake-days:365}")
    private int brakeIntervalDays;
    @Value("${maintenance.rules.tyre-km:10000}")
    private int tyreIntervalKm;
    @Value("${maintenance.rules.tyre-days:180}")
    private int tyreIntervalDays;
    @Value("${maintenance.rules.battery-km:20000}")
    private int batteryIntervalKm;
    @Value("${maintenance.rules.battery-days:365}")
    private int batteryIntervalDays;
    @Value("${maintenance.rules.airfilter-km:12000}")
    private int airFilterIntervalKm;
    @Value("${maintenance.rules.airfilter-days:365}")
    private int airFilterIntervalDays;
    @Value("${maintenance.rules.general-km:10000}")
    private int generalIntervalKm;
    @Value("${maintenance.rules.general-days:180}")
    private int generalIntervalDays;

    private RestTemplate getRestTemplate(String url) {
        if (restTemplate != null && url != null && !url.startsWith("http://localhost") && !url.startsWith("http://127.0.0.1")) {
            return restTemplate;
        }
        return fallbackRestTemplate;
    }

    public MaintenanceRecommendationResponse generateRecommendations(
            MaintenanceRecommendationRequest request, String userEmail, String userRole) {

        if (request == null || request.getVehicleId() == null) {
            throw new IllegalArgumentException("Vehicle ID is required for maintenance evaluation");
        }

        // 1. Fetch vehicle details from book-service
        Map<String, Object> vehicleInfo = fetchVehicleInfo(request.getVehicleId(), userEmail, userRole);
        String regNumber = vehicleInfo != null && vehicleInfo.get("registrationNumber") != null
                ? String.valueOf(vehicleInfo.get("registrationNumber")) : "VEHICLE-" + request.getVehicleId();
        String vehicleType = nonBlankOrDefault(request.getVehicleType(),
                vehicleInfo != null && vehicleInfo.get("vehicleType") != null ? String.valueOf(vehicleInfo.get("vehicleType")) : "Sedan");
        String vehicleModel = nonBlankOrDefault(request.getVehicleModel(),
                vehicleInfo != null && vehicleInfo.get("model") != null
                        ? (vehicleInfo.get("make") != null ? vehicleInfo.get("make") + " " + vehicleInfo.get("model") : String.valueOf(vehicleInfo.get("model")))
                        : "Standard");
        Integer storedMileage = (vehicleInfo != null && vehicleInfo.get("currentMileage") instanceof Number n)
                ? n.intValue() : 0;

        int currentMileage = request.getCurrentMileage() != null ? request.getCurrentMileage() : storedMileage;
        if (currentMileage < 0) {
            throw new IllegalArgumentException("Current mileage cannot be negative");
        }

        // 2. Retrieve completed maintenance history from record-service DB
        List<ServiceRecord> allVehicleRecords = recordRepository.findByVehicleIdOrderByCreatedAtDesc(request.getVehicleId());
        List<ServiceRecord> completedRecords = allVehicleRecords.stream()
                .filter(r -> r.getStatus() == ServiceRecordStatus.COMPLETED)
                .toList();

        LocalDate lastServiceDate = request.getLastServiceDate();
        if (lastServiceDate == null && !completedRecords.isEmpty()) {
            ServiceRecord latest = completedRecords.get(0);
            if (latest.getEndTime() != null) {
                lastServiceDate = latest.getEndTime().toLocalDate();
            } else if (latest.getCreatedAt() != null) {
                lastServiceDate = latest.getCreatedAt().toLocalDate();
            }
        }

        int prevMileage = request.getPreviousServiceMileage() != null ? request.getPreviousServiceMileage() : 0;
        if (prevMileage > currentMileage) {
            throw new IllegalArgumentException("Previous service mileage (" + prevMileage + ") cannot exceed current mileage (" + currentMileage + ")");
        }

        int kmSinceService = Math.max(0, currentMileage - prevMileage);
        long daysSinceService = lastServiceDate != null
                ? Math.max(0, ChronoUnit.DAYS.between(lastServiceDate, LocalDate.now()))
                : (currentMileage > 0 ? 180 : 0);

        String issues = request.getReportedIssues() != null ? request.getReportedIssues().trim() : "";
        String issuesLower = issues.toLowerCase(Locale.ROOT);

        // 3. Fetch live pricing rates from bill-service (with deterministic fallback)
        Map<String, double[]> rateCard = fetchPricingRates();

        // 4. Evaluate configurable maintenance rules
        List<MaintenanceItemDto> items = new ArrayList<>();
        items.add(evaluateRule("Engine Oil Replacement", "Oil & Fluid Service",
                oilIntervalKm, oilIntervalDays, kmSinceService, daysSinceService,
                completedRecords, issuesLower, List.of("oil", "leak", "smoke", "engine"), vehicleType, rateCard));
        items.add(evaluateRule("Brake Inspection", "Brake Services",
                brakeIntervalKm, brakeIntervalDays, kmSinceService, daysSinceService,
                completedRecords, issuesLower, List.of("brake", "squeak", "grind", "abs"), vehicleType, rateCard));
        items.add(evaluateRule("Tyre Inspection", "Tyre Services",
                tyreIntervalKm, tyreIntervalDays, kmSinceService, daysSinceService,
                completedRecords, issuesLower, List.of("tyre", "tire", "wheel", "alignment", "vibrat"), vehicleType, rateCard));
        items.add(evaluateRule("Battery Inspection", "Electrical Systems",
                batteryIntervalKm, batteryIntervalDays, kmSinceService, daysSinceService,
                completedRecords, issuesLower, List.of("battery", "start", "electrical", "light", "alternator"), vehicleType, rateCard));
        items.add(evaluateRule("Air Filter Replacement", "General Maintenance",
                airFilterIntervalKm, airFilterIntervalDays, kmSinceService, daysSinceService,
                completedRecords, issuesLower, List.of("air", "filter", "ac", "mileage", "dust"), vehicleType, rateCard));
        items.add(evaluateRule("General Servicing", "General Maintenance",
                generalIntervalKm, generalIntervalDays, kmSinceService, daysSinceService,
                completedRecords, issuesLower, List.of("service", "noise", "check", "overheat"), vehicleType, rateCard));

        // Sort highest priority first: HIGH_PRIORITY -> DUE -> UPCOMING -> NORMAL
        Map<String, Integer> priorityRank = Map.of("HIGH_PRIORITY", 0, "DUE", 1, "UPCOMING", 2, "NORMAL", 3);
        items.sort(Comparator.comparingInt(i -> priorityRank.getOrDefault(i.getPriority(), 4)));

        // 5. Aggregate estimated costs ONLY for actionable items (HIGH_PRIORITY, DUE, UPCOMING)
        List<MaintenanceItemDto> actionable = items.stream()
                .filter(i -> !"NORMAL".equals(i.getPriority()))
                .toList();
        List<MaintenanceItemDto> costItems = actionable.isEmpty() ? List.of(items.get(0)) : actionable;

        BigDecimal totalSvc = sum(costItems, MaintenanceItemDto::getServiceCharge);
        BigDecimal totalParts = sum(costItems, MaintenanceItemDto::getEstimatedPartsCost);
        BigDecimal totalLabor = sum(costItems, MaintenanceItemDto::getLaborCharges);
        BigDecimal totalTax = sum(costItems, MaintenanceItemDto::getTaxAmount);
        BigDecimal grandTotal = sum(costItems, MaintenanceItemDto::getTotalEstimatedCost);

        MaintenanceRecommendationResponse response = new MaintenanceRecommendationResponse();
        response.setVehicleId(request.getVehicleId());
        response.setRegistrationNumber(regNumber);
        response.setVehicleType(vehicleType);
        response.setVehicleModel(vehicleModel);
        response.setCurrentMileage(currentMileage);
        response.setPreviousServiceMileage(prevMileage);
        response.setLastServiceDate(lastServiceDate);
        response.setReportedIssues(issues);
        response.setTotalEstimatedServiceCharges(totalSvc);
        response.setTotalEstimatedPartsCost(totalParts);
        response.setTotalEstimatedLaborCharges(totalLabor);
        response.setTotalEstimatedTax(totalTax);
        response.setGrandTotalEstimatedCost(grandTotal);
        response.setRecommendations(items);
        response.setPreviousMaintenanceHistory(allVehicleRecords.stream().map(RecordResponse::fromEntity).toList());
        return response;
    }

    private MaintenanceItemDto evaluateRule(
            String taskName, String bookableServiceType,
            int intervalKm, int intervalDays,
            int kmSinceService, long daysSinceService,
            List<ServiceRecord> completedRecords,
            String issuesLower, List<String> issueKeywords,
            String vehicleType, Map<String, double[]> rateCard) {

        boolean issueMatched = issueKeywords.stream().anyMatch(issuesLower::contains);
        double kmRatio = intervalKm > 0 ? (double) kmSinceService / intervalKm : 0.0;
        double dayRatio = intervalDays > 0 ? (double) daysSinceService / intervalDays : 0.0;
        double maxRatio = Math.max(kmRatio, dayRatio);

        String priority;
        String reason;
        if (issueMatched) {
            priority = "HIGH_PRIORITY";
            reason = "Customer-reported issue matches " + taskName.toLowerCase(Locale.ROOT)
                    + " indicators (" + kmSinceService + " km / " + daysSinceService + " days since last service).";
        } else if (maxRatio >= 1.2) {
            priority = "HIGH_PRIORITY";
            reason = String.format("Overdue by %.0f%% of configured interval (%d km / %d days).",
                    (maxRatio - 1.0) * 100, intervalKm, intervalDays);
        } else if (maxRatio >= 1.0) {
            priority = "DUE";
            reason = String.format("Reached configured interval (%d km since service vs %d km interval; %d days vs %d days).",
                    kmSinceService, intervalKm, daysSinceService, intervalDays);
        } else if (maxRatio >= 0.8) {
            priority = "UPCOMING";
            reason = String.format("Approaching configured interval (%d/%d km or %d/%d days).",
                    kmSinceService, intervalKm, daysSinceService, intervalDays);
        } else {
            priority = "NORMAL";
            reason = String.format("Within normal operating window (%d/%d km, %d/%d days).",
                    kmSinceService, intervalKm, daysSinceService, intervalDays);
        }

        // Vehicle-type multiplier for SUV/Truck/EV parts & labor realism
        double multiplier = 1.0;
        String vt = vehicleType.toLowerCase(Locale.ROOT);
        if (vt.contains("suv") || vt.contains("truck")) multiplier = 1.15;
        else if (vt.contains("ev") || vt.contains("electric")) multiplier = 1.10;

        double[] baseRates = rateCard.getOrDefault(bookableServiceType, new double[]{80.0, 70.0});
        BigDecimal labor = BigDecimal.valueOf(baseRates[0] * multiplier).setScale(2, RoundingMode.HALF_UP);
        BigDecimal parts = BigDecimal.valueOf(baseRates[1] * multiplier).setScale(2, RoundingMode.HALF_UP);
        BigDecimal serviceCharge = BigDecimal.valueOf(25.00).setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = labor.add(parts).add(serviceCharge);
        BigDecimal tax = subtotal.multiply(BigDecimal.valueOf(0.10)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP);

        MaintenanceItemDto item = new MaintenanceItemDto();
        item.setTaskName(taskName);
        item.setBookableServiceType(bookableServiceType);
        item.setPriority(priority);
        item.setReason(reason);
        item.setConfiguredIntervalKm(intervalKm);
        item.setConfiguredIntervalDays(intervalDays);
        item.setServiceCharge(serviceCharge);
        item.setEstimatedPartsCost(parts);
        item.setLaborCharges(labor);
        item.setTaxAmount(tax);
        item.setTotalEstimatedCost(total);
        return item;
    }

    public Map<String, Object> getConfiguredRules() {
        Map<String, Object> rules = new LinkedHashMap<>();
        rules.put("evaluationMethod", "RULE_BASED_CONFIGURABLE_INTERVALS");
        rules.put("engineOil", Map.of("intervalKm", oilIntervalKm, "intervalDays", oilIntervalDays));
        rules.put("brakeInspection", Map.of("intervalKm", brakeIntervalKm, "intervalDays", brakeIntervalDays));
        rules.put("tyreInspection", Map.of("intervalKm", tyreIntervalKm, "intervalDays", tyreIntervalDays));
        rules.put("batteryInspection", Map.of("intervalKm", batteryIntervalKm, "intervalDays", batteryIntervalDays));
        rules.put("airFilterReplacement", Map.of("intervalKm", airFilterIntervalKm, "intervalDays", airFilterIntervalDays));
        rules.put("generalServicing", Map.of("intervalKm", generalIntervalKm, "intervalDays", generalIntervalDays));
        return rules;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchVehicleInfo(Long vehicleId, String userEmail, String userRole) {
        try {
            String url = vehicleServiceUrl + "/" + vehicleId;
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Internal-Secret", internalSecret);
            if (userEmail != null) headers.set("X-User-Email", userEmail);
            if (userRole != null) headers.set("X-User-Role", userRole);
            ResponseEntity<Map> res = getRestTemplate(url).exchange(url, HttpMethod.GET, new HttpEntity<>(headers), Map.class);
            return res.getBody();
        } catch (Exception e) {
            log.warn("Could not fetch vehicle {} from book-service ({}), proceeding with request payload", vehicleId, e.getMessage());
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, double[]> fetchPricingRates() {
        Map<String, double[]> rates = new HashMap<>();
        rates.put("General Maintenance", new double[]{80.0, 70.0});
        rates.put("Oil & Fluid Service", new double[]{60.0, 90.0});
        rates.put("Brake Services", new double[]{120.0, 130.0});
        rates.put("Tyre Services", new double[]{50.0, 200.0});
        rates.put("Engine Repair", new double[]{300.0, 250.0});
        rates.put("Electrical Systems", new double[]{150.0, 100.0});
        rates.put("Body & Paint", new double[]{200.0, 300.0});
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Internal-Secret", internalSecret);
            ResponseEntity<Map> res = getRestTemplate(billingPricingUrl)
                    .exchange(billingPricingUrl, HttpMethod.GET, new HttpEntity<>(headers), Map.class);
            if (res.getBody() != null && res.getBody().get("services") instanceof Map<?, ?> svcMap) {
                for (Map.Entry<?, ?> entry : svcMap.entrySet()) {
                    if (entry.getValue() instanceof Map<?, ?> vals) {
                        double labor = ((Number) vals.get("labor")).doubleValue();
                        double parts = ((Number) vals.get("parts")).doubleValue();
                        rates.put(String.valueOf(entry.getKey()), new double[]{labor, parts});
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Using fallback pricing rates (bill-service unreachable: {})", e.getMessage());
        }
        return rates;
    }

    private BigDecimal sum(List<MaintenanceItemDto> items, java.util.function.Function<MaintenanceItemDto, BigDecimal> getter) {
        return items.stream().map(getter).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
    }

    private String nonBlankOrDefault(String val, String fallback) {
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }
}
