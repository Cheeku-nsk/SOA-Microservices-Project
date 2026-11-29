package com.klu.microservices.book.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.microservices.book.dto.BayResponse;
import com.klu.microservices.book.dto.BookingRequest;
import com.klu.microservices.book.dto.BookingResponse;
import com.klu.microservices.book.exception.GlobalExceptionHandler;
import com.klu.microservices.book.service.BookingService;
import com.klu.microservices.book.service.SlotService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookingController Contract & Validation Tests")
class BookingControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private BookingService bookingService;

    @Mock
    private SlotService slotService;

    @BeforeEach
    void setUp() {
        BookingController controller = new BookingController();
        ReflectionTestUtils.setField(controller, "bookingService", bookingService);
        ReflectionTestUtils.setField(controller, "slotService", slotService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /bookings/bays returns workshop bays")
    void getBaysSuccess() throws Exception {
        BayResponse bay = new BayResponse();
        bay.setBayId(1L);
        bay.setBayNumber("Bay 1");
        bay.setBayType("Express Maintenance");
        bay.setStatus("AVAILABLE");
        when(slotService.getAllBays()).thenReturn(List.of(bay));

        mockMvc.perform(get("/bookings/bays"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bayNumber").value("Bay 1"));
    }

    @Test
    @DisplayName("POST /bookings rejects invalid DTO via GlobalExceptionHandler")
    void createBookingValidationError() throws Exception {
        BookingRequest invalid = new BookingRequest();

        mockMvc.perform(post("/bookings")
                        .header("X-User-Email", "alice@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));
    }

    @Test
    @DisplayName("POST /bookings returns 201 Created for valid request")
    void createBookingCreated() throws Exception {
        BookingRequest req = new BookingRequest();
        req.setVehicleId(10L);
        req.setSlotId(50L);
        req.setServiceType("General Maintenance");

        BookingResponse res = new BookingResponse();
        res.setBookingId(99L);
        res.setStatus("CONFIRMED");
        when(bookingService.createBooking(any(BookingRequest.class), eq("alice@example.com"), isNull())).thenReturn(res);

        mockMvc.perform(post("/bookings")
                        .header("X-User-Email", "alice@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingId").value(99L))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    @DisplayName("Full CRUD and status endpoints behave according to roles and rules")
    void bookingCrudAndStatusEndpoints() throws Exception {
        BookingResponse res = new BookingResponse();
        res.setBookingId(99L);
        res.setStatus("CONFIRMED");
        res.setServiceType("Brake Services");

        when(bookingService.getMyBookings("alice@example.com")).thenReturn(List.of(res));
        when(bookingService.getAllBookings()).thenReturn(List.of(res));
        when(bookingService.getBookingById(99L, "alice@example.com", "CUSTOMER")).thenReturn(res);
        when(bookingService.updateBooking(eq(99L), any(), eq("alice@example.com"), eq("CUSTOMER"))).thenReturn(res);
        when(bookingService.cancelBooking(99L, "alice@example.com", "CUSTOMER")).thenReturn(res);
        when(bookingService.updateBookingStatus(99L, "COMPLETED")).thenReturn(res);

        mockMvc.perform(get("/bookings/my").header("X-User-Email", "alice@example.com"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/bookings").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/bookings").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/bookings/99").header("X-User-Email", "alice@example.com").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isOk());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/bookings/99")
                        .header("X-User-Email", "alice@example.com")
                        .header("X-User-Role", "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Updated\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/bookings/99/cancel")
                        .header("X-User-Email", "alice@example.com")
                        .header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isOk());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/bookings/99/status")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/bookings/99")
                        .header("X-User-Email", "alice@example.com")
                        .header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/bookings")
                        .header("X-User-Email", "alice@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Malformed Request"));
    }
}
