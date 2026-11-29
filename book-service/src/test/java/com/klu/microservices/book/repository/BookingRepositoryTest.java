package com.klu.microservices.book.repository;

import com.klu.microservices.book.entity.Booking;
import com.klu.microservices.book.entity.Customer;
import com.klu.microservices.book.entity.ServiceBay;
import com.klu.microservices.book.entity.Slot;
import com.klu.microservices.book.entity.Vehicle;
import com.klu.microservices.book.entity.enums.BayStatus;
import com.klu.microservices.book.entity.enums.BookingStatus;
import com.klu.microservices.book.entity.enums.SlotStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("Book Service JPA Repository Integration Tests")
class BookingRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private ServiceBayRepository bayRepository;

    @Autowired
    private SlotRepository slotRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Test
    @DisplayName("Persists and queries Customer, Vehicle, Bay, Slot, and Booking entities")
    void persistsAndQueriesBookingGraph() {
        Customer c = new Customer();
        c.setName("Repo Customer");
        c.setEmail("repo.cust@precisionauto.com");
        c.setPhone("9999999999");
        c = customerRepository.save(c);

        Vehicle v = new Vehicle();
        v.setCustomer(c);
        v.setRegistrationNumber("MH01-REPO1");
        v.setMake("Hyundai");
        v.setModel("Creta");
        v.setYear(2024);
        v = vehicleRepository.save(v);

        ServiceBay bay = new ServiceBay();
        bay.setBayNumber("Bay R1");
        bay.setBayType("Express");
        bay.setStatus(BayStatus.AVAILABLE);
        bay = bayRepository.save(bay);

        Slot slot = new Slot();
        slot.setServiceBay(bay);
        slot.setSlotDate(LocalDate.now().plusDays(1));
        slot.setStartTime(LocalTime.of(9, 0));
        slot.setEndTime(LocalTime.of(10, 30));
        slot.setStatus(SlotStatus.BOOKED);
        slot = slotRepository.save(slot);

        Booking booking = new Booking();
        booking.setCustomer(c);
        booking.setVehicle(v);
        booking.setSlot(slot);
        booking.setServiceType("General Maintenance");
        booking.setStatus(BookingStatus.CONFIRMED);
        booking = bookingRepository.save(booking);

        assertThat(vehicleRepository.existsByRegistrationNumber("MH01-REPO1")).isTrue();
        assertThat(bookingRepository.findByCustomer_Email("repo.cust@precisionauto.com")).hasSize(1);
        assertThat(bookingRepository.existsBySlot_SlotIdAndStatusIn(
                slot.getSlotId(), java.util.List.of(BookingStatus.CONFIRMED))).isTrue();
        assertThat(booking.getBookingId()).isNotNull();
    }
}
