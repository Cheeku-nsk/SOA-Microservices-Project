package com.klu.microservices.book.service;

import com.klu.microservices.book.dto.BookingRequest;
import com.klu.microservices.book.dto.BookingResponse;
import com.klu.microservices.book.entity.Booking;
import com.klu.microservices.book.entity.Customer;
import com.klu.microservices.book.entity.ServiceBay;
import com.klu.microservices.book.entity.Slot;
import com.klu.microservices.book.entity.Vehicle;
import com.klu.microservices.book.entity.enums.BayStatus;
import com.klu.microservices.book.entity.enums.BookingStatus;
import com.klu.microservices.book.entity.enums.SlotStatus;
import com.klu.microservices.book.repository.BookingRepository;
import com.klu.microservices.book.repository.SlotRepository;
import com.klu.microservices.book.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookingService Unit Tests (JUnit 5 + AssertJ)")
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private SlotRepository slotRepository;

    @InjectMocks
    private BookingService bookingService;

    private Customer owner;
    private Vehicle vehicle;
    private Slot slot;

    @BeforeEach
    void setUp() {
        owner = new Customer();
        owner.setCustomerId(1L);
        owner.setName("Alice");
        owner.setEmail("alice@example.com");

        vehicle = new Vehicle();
        vehicle.setVehicleId(10L);
        vehicle.setCustomer(owner);
        vehicle.setRegistrationNumber("AP-16-AB-1234");
        vehicle.setMake("Toyota");
        vehicle.setModel("Camry");

        ServiceBay bay = new ServiceBay();
        bay.setBayId(1L);
        bay.setBayNumber("Bay 1");
        bay.setBayType("Express Maintenance");
        bay.setStatus(BayStatus.AVAILABLE);

        slot = new Slot();
        slot.setSlotId(50L);
        slot.setServiceBay(bay);
        slot.setSlotDate(LocalDate.now().plusDays(2));
        slot.setStartTime(LocalTime.of(10, 30));
        slot.setEndTime(LocalTime.of(12, 0));
        slot.setStatus(SlotStatus.AVAILABLE);
    }

    @Test
    @DisplayName("Creates confirmed booking and marks slot BOOKED")
    void createBookingSuccess() {
        BookingRequest req = new BookingRequest();
        req.setVehicleId(10L);
        req.setSlotId(50L);
        req.setServiceType("General Maintenance");

        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
        when(slotRepository.findById(50L)).thenReturn(Optional.of(slot));
        when(bookingRepository.existsBySlot_SlotIdAndStatusIn(eq(50L), anyList())).thenReturn(false);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setBookingId(99L);
            return b;
        });

        BookingResponse res = bookingService.createBooking(req, "alice@example.com", "Alice");

        assertThat(res.getBookingId()).isEqualTo(99L);
        assertThat(res.getStatus()).isEqualTo("CONFIRMED");
        assertThat(slot.getStatus()).isEqualTo(SlotStatus.BOOKED);
    }

    @Test
    @DisplayName("Rejects booking when slot already has an active booking")
    void rejectsActiveSlotConflict() {
        BookingRequest req = new BookingRequest();
        req.setVehicleId(10L);
        req.setSlotId(50L);
        req.setServiceType("General Maintenance");

        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
        when(slotRepository.findById(50L)).thenReturn(Optional.of(slot));
        when(bookingRepository.existsBySlot_SlotIdAndStatusIn(eq(50L), anyList())).thenReturn(true);

        assertThatThrownBy(() -> bookingService.createBooking(req, "alice@example.com", "Alice"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already associated with an existing booking");
    }

    @Test
    @DisplayName("Cancelling a booking releases the slot back to AVAILABLE")
    void cancelBookingReleasesSlot() {
        slot.setStatus(SlotStatus.BOOKED);
        Booking booking = new Booking();
        booking.setBookingId(99L);
        booking.setCustomer(owner);
        booking.setVehicle(vehicle);
        booking.setSlot(slot);
        booking.setStatus(BookingStatus.CONFIRMED);

        when(bookingRepository.findById(99L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse res = bookingService.cancelBooking(99L, "alice@example.com", "CUSTOMER");

        assertThat(res.getStatus()).isEqualTo("CANCELLED");
        assertThat(slot.getStatus()).isEqualTo(SlotStatus.AVAILABLE);
    }

    @Test
    @DisplayName("Updates booking notes and service type for owner")
    void updateBookingSuccess() {
        Booking booking = new Booking();
        booking.setBookingId(99L);
        booking.setCustomer(owner);
        booking.setVehicle(vehicle);
        booking.setSlot(slot);
        booking.setServiceType("General Maintenance");
        booking.setStatus(BookingStatus.CONFIRMED);

        com.klu.microservices.book.dto.UpdateBookingRequest req = new com.klu.microservices.book.dto.UpdateBookingRequest();
        req.setServiceType("Brake Services");
        req.setNotes("Check front rotors");

        when(bookingRepository.findById(99L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse res = bookingService.updateBooking(99L, req, "alice@example.com", "CUSTOMER");

        assertThat(res.getServiceType()).isEqualTo("Brake Services");
        assertThat(res.getNotes()).isEqualTo("Check front rotors");
    }

    @Test
    @DisplayName("Deletes unstarted booking and releases slot")
    void deleteBookingReleasesSlot() {
        slot.setStatus(SlotStatus.BOOKED);
        Booking booking = new Booking();
        booking.setBookingId(99L);
        booking.setCustomer(owner);
        booking.setVehicle(vehicle);
        booking.setSlot(slot);
        booking.setStatus(BookingStatus.CONFIRMED);

        when(bookingRepository.findById(99L)).thenReturn(Optional.of(booking));

        bookingService.deleteBooking(99L, "alice@example.com", "CUSTOMER");

        assertThat(slot.getStatus()).isEqualTo(SlotStatus.AVAILABLE);
        org.mockito.Mockito.verify(bookingRepository).delete(booking);
    }

    @Test
    @DisplayName("Rejects viewing another customer's booking")
    void rejectsUnauthorizedBookingRead() {
        Booking booking = new Booking();
        booking.setBookingId(99L);
        booking.setCustomer(owner);
        when(bookingRepository.findById(99L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.getBookingById(99L, "eve@example.com", "CUSTOMER"))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Forbidden");
    }
}
