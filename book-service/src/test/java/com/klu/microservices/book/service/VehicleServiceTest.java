package com.klu.microservices.book.service;

import com.klu.microservices.book.dto.VehicleRequest;
import com.klu.microservices.book.dto.VehicleResponse;
import com.klu.microservices.book.entity.Customer;
import com.klu.microservices.book.entity.Vehicle;
import com.klu.microservices.book.repository.BookingRepository;
import com.klu.microservices.book.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("VehicleService Unit Tests (JUnit 5 + AssertJ)")
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private CustomerService customerService;

    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private VehicleService vehicleService;

    private Customer owner;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        owner = new Customer();
        owner.setCustomerId(10L);
        owner.setName("Alice");
        owner.setEmail("alice@example.com");

        vehicle = new Vehicle();
        vehicle.setVehicleId(100L);
        vehicle.setCustomer(owner);
        vehicle.setRegistrationNumber("AP-16-AB-1234");
        vehicle.setMake("Toyota");
        vehicle.setModel("Camry");
        vehicle.setYear(2023);
        vehicle.setVehicleType("Sedan");
        vehicle.setFuelType("Petrol");
    }

    @Test
    @DisplayName("Registers a new vehicle with normalized uppercase registration number")
    void addVehicleSuccess() {
        VehicleRequest req = new VehicleRequest();
        req.setRegistrationNumber("ap-16-ab-1234");
        req.setMake("Toyota");
        req.setModel("Camry");
        req.setYear(2023);

        when(vehicleRepository.existsByRegistrationNumber("AP-16-AB-1234")).thenReturn(false);
        when(customerService.getOrCreateCustomer("alice@example.com", "Alice")).thenReturn(owner);
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(vehicle);

        VehicleResponse res = vehicleService.addVehicle(req, "alice@example.com", "Alice");

        assertThat(res.getRegistrationNumber()).isEqualTo("AP-16-AB-1234");
        assertThat(res.getCustomerEmail()).isEqualTo("alice@example.com");
    }

    @Test
    @DisplayName("Rejects duplicate registration numbers")
    void rejectsDuplicateRegistration() {
        VehicleRequest req = new VehicleRequest();
        req.setRegistrationNumber("AP-16-AB-1234");
        req.setMake("Toyota");
        req.setModel("Camry");
        req.setYear(2023);

        when(vehicleRepository.existsByRegistrationNumber("AP-16-AB-1234")).thenReturn(true);

        assertThatThrownBy(() -> vehicleService.addVehicle(req, "alice@example.com", "Alice"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already registered");
    }

    @Test
    @DisplayName("Prevents cross-customer vehicle updates with SecurityException")
    void rejectsCrossCustomerUpdate() {
        VehicleRequest req = new VehicleRequest();
        req.setRegistrationNumber("AP-16-AB-1234");
        req.setMake("Honda");
        req.setModel("Civic");
        req.setYear(2024);

        when(vehicleRepository.findById(100L)).thenReturn(Optional.of(vehicle));

        assertThatThrownBy(() -> vehicleService.updateVehicle(100L, req, "other@example.com"))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("permission to modify");
    }

    @Test
    @DisplayName("Prevents deleting vehicle with active bookings")
    void rejectsDeleteWithActiveBookings() {
        when(vehicleRepository.findById(100L)).thenReturn(Optional.of(vehicle));
        when(bookingRepository.existsByVehicle_VehicleIdAndStatusIn(eq(100L), anyList())).thenReturn(true);

        assertThatThrownBy(() -> vehicleService.deleteVehicle(100L, "alice@example.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("active or upcoming bookings");
    }

    @Test
    @DisplayName("Deletes vehicle when owned by customer and no active bookings exist")
    void deletesUnbookedVehicle() {
        when(vehicleRepository.findById(100L)).thenReturn(Optional.of(vehicle));
        when(bookingRepository.existsByVehicle_VehicleIdAndStatusIn(eq(100L), anyList())).thenReturn(false);

        vehicleService.deleteVehicle(100L, "alice@example.com");

        verify(vehicleRepository).delete(vehicle);
    }
}
