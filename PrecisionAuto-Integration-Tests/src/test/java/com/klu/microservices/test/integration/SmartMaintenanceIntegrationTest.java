package com.klu.microservices.test.integration;

import com.klu.microservices.test.config.RestAssuredConfig;
import com.klu.microservices.test.utils.AuthHelper;
import com.klu.microservices.test.utils.TestData;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@DisplayName("PrecisionAuto Care — Smart Vehicle Maintenance Integration Tests")
public class SmartMaintenanceIntegrationTest extends BaseIntegrationTest {

    @Test
    @DisplayName("1. Generate rule-based maintenance recommendations and estimated costs for a registered vehicle")
    void testSmartMaintenanceRecommendationsAndCostEstimation() {
        String email = TestData.uniqueCustomerEmail();
        String token = AuthHelper.registerAndGetCustomerToken("Maint Cust", email, TestData.DEFAULT_PASSWORD);

        String regNumber = TestData.uniqueRegistrationNumber();
        Response vehRes = given()
                .spec(RestAssuredConfig.authenticatedRequest(token))
                .body(TestData.createVehicleRequest(regNumber))
                .when()
                .post("/vehicles");
        Long vehicleId = vehRes.jsonPath().getLong("vehicleId");

        Map<String, Object> req = new HashMap<>();
        req.put("vehicleId", vehicleId);
        req.put("currentMileage", 16000);
        req.put("previousServiceMileage", 10000);
        req.put("reportedIssues", "Brake squeak and weak battery");

        given()
                .spec(RestAssuredConfig.authenticatedRequest(token))
                .body(req)
                .when()
                .post("/maintenance/recommendations")
                .then()
                .statusCode(200)
                .body("vehicleId", equalTo(vehicleId.intValue()))
                .body("evaluationMethod", equalTo("RULE_BASED_CONFIGURABLE_INTERVALS"))
                .body("costType", equalTo("ESTIMATED_COST"))
                .body("recommendations", hasSize(6))
                .body("grandTotalEstimatedCost", greaterThan(0.0f));
    }

    @Test
    @DisplayName("2. Unauthenticated request to /maintenance/recommendations returns 401")
    void testMaintenanceRequiresAuthentication() {
        Map<String, Object> req = new HashMap<>();
        req.put("vehicleId", 1L);
        given()
                .spec(RestAssuredConfig.baseRequest())
                .body(req)
                .when()
                .post("/maintenance/recommendations")
                .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("3. Invalid negative mileage returns 400 Bad Request")
    void testMaintenanceRejectsNegativeMileage() {
        String email = TestData.uniqueCustomerEmail();
        String token = AuthHelper.registerAndGetCustomerToken("Maint Neg Cust", email, TestData.DEFAULT_PASSWORD);

        Map<String, Object> req = new HashMap<>();
        req.put("vehicleId", 1L);
        req.put("currentMileage", -100);

        given()
                .spec(RestAssuredConfig.authenticatedRequest(token))
                .body(req)
                .when()
                .post("/maintenance/recommendations")
                .then()
                .statusCode(400);
    }

    @Test
    @DisplayName("4. End-to-end Smart Maintenance: Recommend -> Book Recommended Service -> Complete -> Recalculate")
    void testSmartMaintenanceEndToEndBookAndRecalculate() {
        String adminToken = AuthHelper.getAdminToken();
        String custEmail = TestData.uniqueCustomerEmail();
        String custToken = AuthHelper.registerAndGetCustomerToken("Maint E2E", custEmail, TestData.DEFAULT_PASSWORD);
        String techToken = AuthHelper.registerAndApproveTechnician("Maint Tech", TestData.uniqueTechnicianEmail(), TestData.DEFAULT_PASSWORD, adminToken);

        Long vehicleId = given().spec(RestAssuredConfig.authenticatedRequest(custToken))
                .body(TestData.createVehicleRequest(TestData.uniqueRegistrationNumber()))
                .when().post("/vehicles").jsonPath().getLong("vehicleId");

        // 1. Get recommendation
        Map<String, Object> maintReq = new HashMap<>();
        maintReq.put("vehicleId", vehicleId);
        maintReq.put("currentMileage", 16000);
        maintReq.put("previousServiceMileage", 10000);
        maintReq.put("reportedIssues", "Brake squeak");

        String recommendedService = given().spec(RestAssuredConfig.authenticatedRequest(custToken))
                .body(maintReq).when().post("/maintenance/recommendations")
                .then().statusCode(200).extract().path("recommendations[0].bookableServiceType");

        // 2. Book recommended service
        Long slotId = given().spec(RestAssuredConfig.baseRequest())
                .queryParam("date", java.time.LocalDate.now().plusDays(15).toString())
                .when().get("/bookings/slots").jsonPath()
                .getLong("find { it.status == 'AVAILABLE' }.slotId");

        Long bookingId = given().spec(RestAssuredConfig.authenticatedRequest(custToken))
                .body(TestData.createBookingRequest(vehicleId, slotId, recommendedService, "Booked via Smart Maintenance"))
                .when().post("/bookings").then().statusCode(201).extract().jsonPath().getLong("bookingId");

        Long recordId = given().spec(RestAssuredConfig.authenticatedRequest(custToken))
                .when().get("/records/customer").jsonPath()
                .getLong("find { it.bookingId == " + bookingId + " }.recordId");

        // 3. Technician completes service
        given().spec(RestAssuredConfig.authenticatedRequest(techToken))
                .body(Map.of("status", "IN_PROGRESS")).when().put("/records/" + recordId + "/status").then().statusCode(200);
        given().spec(RestAssuredConfig.authenticatedRequest(techToken))
                .body(Map.of("status", "COMPLETED", "remarks", "Completed recommended brake service"))
                .when().put("/records/" + recordId + "/status").then().statusCode(200);

        // 4. Recalculate after completion -> history now includes completed record
        given().spec(RestAssuredConfig.authenticatedRequest(custToken))
                .body(Map.of("vehicleId", vehicleId, "currentMileage", 16000, "previousServiceMileage", 16000))
                .when().post("/maintenance/recommendations")
                .then()
                .statusCode(200)
                .body("previousMaintenanceHistory.size()", greaterThanOrEqualTo(1));
    }
}
