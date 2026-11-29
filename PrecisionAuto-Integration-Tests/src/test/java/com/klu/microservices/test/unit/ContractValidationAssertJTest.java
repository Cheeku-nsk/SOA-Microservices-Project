package com.klu.microservices.test.unit;

import com.klu.microservices.test.config.TestConfig;
import com.klu.microservices.test.utils.TestData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PrecisionAuto Care — AssertJ Contract & Pricing Verification Tests (Offline)")
public class ContractValidationAssertJTest {

    @Test
    @DisplayName("Gateway route prefixes and base URL conform to SOA contract")
    void verifyGatewayRouteContract() {
        assertThat(TestConfig.BASE_URL).startsWith("http://localhost:");
        assertThat(TestConfig.AUTH_PREFIX).isEqualTo("/auth");
        assertThat(TestConfig.VEHICLES_PREFIX).isEqualTo("/vehicles");
        assertThat(TestConfig.BOOKINGS_PREFIX).isEqualTo("/bookings");
        assertThat(TestConfig.RECORDS_PREFIX).isEqualTo("/records");
        assertThat(TestConfig.BILLING_PREFIX).isEqualTo("/billing");
    }

    @Test
    @DisplayName("Brake Services itemized invoice breakdown matches AssertJ precision assertions")
    void verifyBrakeServicesCalculationWithAssertJ() {
        Map<String, Object> calc = TestData.calculateExpectedInvoice("Brake Services", new BigDecimal("15.00"));

        assertThat((BigDecimal) calc.get("laborCharges")).isEqualByComparingTo("120.00");
        assertThat((BigDecimal) calc.get("partsCharges")).isEqualByComparingTo("130.00");
        assertThat((BigDecimal) calc.get("additionalCharges")).isEqualByComparingTo("15.00");
        assertThat((BigDecimal) calc.get("subtotal")).isEqualByComparingTo("265.00");
        assertThat((BigDecimal) calc.get("taxAmount")).isEqualByComparingTo("26.50");
        assertThat((BigDecimal) calc.get("totalAmount")).isEqualByComparingTo("291.50");
    }
}
