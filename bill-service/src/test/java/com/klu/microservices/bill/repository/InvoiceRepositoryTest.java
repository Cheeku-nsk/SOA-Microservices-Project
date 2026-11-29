package com.klu.microservices.bill.repository;

import com.klu.microservices.bill.entity.Invoice;
import com.klu.microservices.bill.entity.enums.PaymentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("InvoiceRepository JPA Integration Tests")
class InvoiceRepositoryTest {

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Test
    @DisplayName("Persists invoices and computes aggregate sum and average queries")
    void persistsAndAggregatesInvoices() {
        Invoice inv1 = new Invoice();
        inv1.setInvoiceNumber("INV-REPO-001");
        inv1.setServiceRecordId(11L);
        inv1.setBookingId(11L);
        inv1.setCustomerEmail("repo.bill@precisionauto.com");
        inv1.setTotalAmount(new BigDecimal("100.00"));
        inv1.setPaymentStatus(PaymentStatus.ISSUED);
        inv1.setGeneratedAt(LocalDateTime.now().minusMinutes(5));
        invoiceRepository.save(inv1);

        Invoice inv2 = new Invoice();
        inv2.setInvoiceNumber("INV-REPO-002");
        inv2.setServiceRecordId(12L);
        inv2.setBookingId(12L);
        inv2.setCustomerEmail("repo.bill@precisionauto.com");
        inv2.setTotalAmount(new BigDecimal("200.00"));
        inv2.setPaymentStatus(PaymentStatus.ISSUED);
        inv2.setGeneratedAt(LocalDateTime.now());
        invoiceRepository.save(inv2);

        assertThat(invoiceRepository.findByServiceRecordId(11L)).isPresent();
        assertThat(invoiceRepository.findByInvoiceNumber("INV-REPO-002")).isPresent();
        assertThat(invoiceRepository.findByCustomerEmailIgnoreCaseOrderByGeneratedAtDesc("REPO.BILL@PRECISIONAUTO.COM"))
                .hasSize(2);
        assertThat(invoiceRepository.sumTotalAmount()).isEqualByComparingTo("300.00");
        assertThat(invoiceRepository.avgTotalAmount()).isEqualByComparingTo("150.00");
        assertThat(invoiceRepository.findTop5ByOrderByGeneratedAtDesc()).hasSize(2);
    }
}
