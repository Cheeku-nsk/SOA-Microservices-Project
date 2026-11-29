package com.klu.microservices.test.integration;

import com.klu.microservices.test.config.RestAssuredConfig;
import com.klu.microservices.test.config.TestConfig;
import com.klu.microservices.test.utils.AuthHelper;
import com.klu.microservices.test.utils.TestData;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.HttpURLConnection;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("PrecisionAuto Care — Direct Port Security, Profile CRUD & Admin User CRUD Integration Tests")
public class DirectPortSecurityIntegrationTest extends BaseIntegrationTest {

    private boolean isPortOpen(int port) {
        try {
            HttpURLConnection conn = (HttpURLConnection) URI.create("http://localhost:" + port + "/actuator/health").toURL().openConnection();
            conn.setConnectTimeout(1000);
            conn.setReadTimeout(1000);
            conn.connect();
            return conn.getResponseCode() > 0;
        } catch (Exception e) {
            return false;
        }
    }

    @Test
    @DisplayName("1. Direct microservice ports reject unauthenticated requests (401) or are network-isolated in Docker")
    void testDirectPortAccessCannotBypassSecurity() {
        String[] directUrls = {
                "http://localhost:2004/auth/users",
                "http://localhost:2005/bookings",
                "http://localhost:2006/records",
                "http://localhost:2007/billing/admin/invoices"
        };

        if (!isPortOpen(2004)) {
            // Docker mode: internal ports must NOT be reachable from host/public network
            for (String url : directUrls) {
                assertThrows(Exception.class, () -> RestAssured.given().when().get(url),
                        "Internal service port must remain private in Docker: " + url);
            }
            return;
        }

        for (String url : directUrls) {
            RestAssured.given()
                    .header("X-User-Role", "ADMIN")
                    .header("X-User-Email", TestConfig.ADMIN_EMAIL)
                    .when()
                    .get(url)
                    .then()
                    .statusCode(401)
                    .body("error", equalTo("Unauthorized"));
        }
    }

    @Test
    @DisplayName("2. Customer JWT cannot escalate role on direct ports (403) or ports are isolated in Docker")
    void testCustomerJwtCannotEscalateRoleOnDirectPorts() {
        String customerEmail = TestData.uniqueCustomerEmail();
        String customerToken = AuthHelper.registerAndGetCustomerToken("Direct Port Tester", customerEmail, TestData.DEFAULT_PASSWORD);

        String[] adminDirectUrls = {
                "http://localhost:2004/auth/users",
                "http://localhost:2005/bookings",
                "http://localhost:2006/records",
                "http://localhost:2007/billing/admin/invoices"
        };

        if (!isPortOpen(2004)) {
            // Docker mode: verify Gateway enforces 403 on escalated role header as well
            given()
                    .spec(RestAssuredConfig.authenticatedRequest(customerToken))
                    .header("X-User-Role", "ADMIN")
                    .when()
                    .get(TestConfig.AUTH_PREFIX + "/users")
                    .then()
                    .statusCode(403);
            return;
        }

        for (String url : adminDirectUrls) {
            RestAssured.given()
                    .header("Authorization", "Bearer " + customerToken)
                    .header("X-User-Role", "ADMIN")
                    .when()
                    .get(url)
                    .then()
                    .statusCode(403)
                    .body("error", equalTo("Forbidden"));
        }
    }

    @Test
    @DisplayName("3. Authenticated user profile GET and PUT CRUD via API Gateway")
    void testProfileGetAndUpdateCrud() {
        String email = TestData.uniqueCustomerEmail();
        String token = AuthHelper.registerAndGetCustomerToken("Profile User", email, TestData.DEFAULT_PASSWORD);

        given()
                .spec(RestAssuredConfig.authenticatedRequest(token))
                .when()
                .get(TestConfig.AUTH_PREFIX + "/profile")
                .then()
                .statusCode(200)
                .body("email", equalTo(email))
                .body("name", equalTo("Profile User"))
                .body("password", nullValue());

        Map<String, String> updateBody = new HashMap<>();
        updateBody.put("name", "Profile User Updated");

        given()
                .spec(RestAssuredConfig.authenticatedRequest(token))
                .body(updateBody)
                .when()
                .put(TestConfig.AUTH_PREFIX + "/profile")
                .then()
                .statusCode(200)
                .body("name", equalTo("Profile User Updated"));
    }

    @Test
    @DisplayName("4. Administrator user management CRUD (/auth/users) via API Gateway")
    void testAdminUserManagementCrud() {
        String adminToken = AuthHelper.getAdminToken();
        String email = TestData.uniqueCustomerEmail();
        Response reg = AuthHelper.registerCustomer("Managed User", email, TestData.DEFAULT_PASSWORD);
        Long userId = reg.jsonPath().getLong("userId");

        given()
                .spec(RestAssuredConfig.authenticatedRequest(adminToken))
                .when()
                .get(TestConfig.AUTH_PREFIX + "/users/" + userId)
                .then()
                .statusCode(200)
                .body("email", equalTo(email));

        Map<String, String> adminUpdate = new HashMap<>();
        adminUpdate.put("name", "Managed User Edited");
        given()
                .spec(RestAssuredConfig.authenticatedRequest(adminToken))
                .body(adminUpdate)
                .when()
                .put(TestConfig.AUTH_PREFIX + "/users/" + userId)
                .then()
                .statusCode(200)
                .body("name", equalTo("Managed User Edited"));

        given()
                .spec(RestAssuredConfig.authenticatedRequest(adminToken))
                .when()
                .delete(TestConfig.AUTH_PREFIX + "/users/" + userId)
                .then()
                .statusCode(200)
                .body("message", containsString("deleted"));
    }

    @Test
    @DisplayName("5. Health check endpoints are UP for Gateway & Eureka (and direct ports when local)")
    void testAllActuatorHealthEndpoints() {
        RestAssured.given().when().get("http://localhost:8761/actuator/health").then().statusCode(200).body("status", equalTo("UP"));
        RestAssured.given().when().get(TestConfig.BASE_URL + "/actuator/health").then().statusCode(200).body("status", equalTo("UP"));

        if (isPortOpen(2004)) {
            for (String url : new String[]{
                    "http://localhost:2004/actuator/health",
                    "http://localhost:2005/actuator/health",
                    "http://localhost:2006/actuator/health",
                    "http://localhost:2007/actuator/health"
            }) {
                RestAssured.given().when().get(url).then().statusCode(200).body("status", equalTo("UP"));
            }
        }
    }
}
