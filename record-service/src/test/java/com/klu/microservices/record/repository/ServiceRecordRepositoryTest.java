package com.klu.microservices.record.repository;

import com.klu.microservices.record.entity.ServiceRecord;
import com.klu.microservices.record.entity.enums.ServiceRecordStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("ServiceRecordRepository JPA Integration Tests")
class ServiceRecordRepositoryTest {

    @Autowired
    private ServiceRecordRepository repository;

    @Test
    @DisplayName("Persists and queries service records by bookingId, customerEmail, technicianId, and status")
    void persistsAndQueriesServiceRecords() {
        ServiceRecord r = new ServiceRecord();
        r.setBookingId(901L);
        r.setVehicleId(88L);
        r.setServiceType("Oil & Fluid Service");
        r.setCustomerEmail("repo.rec@precisionauto.com");
        r.setTechnicianId(12L);
        r.setMechanic("tech@precisionauto.com");
        r.setStatus(ServiceRecordStatus.IN_PROGRESS);
        repository.save(r);

        Optional<ServiceRecord> byBooking = repository.findByBookingId(901L);
        assertThat(byBooking).isPresent();

        List<ServiceRecord> byCustomer = repository.findByCustomerEmailOrderByCreatedAtDesc("repo.rec@precisionauto.com");
        assertThat(byCustomer).hasSize(1);

        List<ServiceRecord> byTech = repository.findByTechnicianIdOrderByCreatedAtDesc(12L);
        assertThat(byTech).hasSize(1);

        List<ServiceRecord> byStatus = repository.findByStatusOrderByCreatedAtDesc(ServiceRecordStatus.IN_PROGRESS);
        assertThat(byStatus).extracting(ServiceRecord::getBookingId).contains(901L);
    }
}
