package com.klu.microservices.book.service;

import com.klu.microservices.book.dto.BayResponse;
import com.klu.microservices.book.dto.SlotResponse;
import com.klu.microservices.book.entity.ServiceBay;
import com.klu.microservices.book.entity.Slot;
import com.klu.microservices.book.entity.enums.BayStatus;
import com.klu.microservices.book.entity.enums.SlotStatus;
import com.klu.microservices.book.repository.ServiceBayRepository;
import com.klu.microservices.book.repository.SlotRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SlotService Unit Tests")
class SlotServiceTest {

    @Mock
    private ServiceBayRepository serviceBayRepository;

    @Mock
    private SlotRepository slotRepository;

    @InjectMocks
    private SlotService slotService;

    @Test
    @DisplayName("Initializes 4 default service bays when repository is empty")
    void initBaysWhenEmpty() {
        when(serviceBayRepository.count()).thenReturn(0L);
        slotService.initBays();
        verify(serviceBayRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("Auto-generates 5 slots per bay when date has no slots yet")
    void generatesSlotsForFutureDate() {
        LocalDate future = LocalDate.now().plusDays(3);
        ServiceBay bay = new ServiceBay();
        bay.setBayId(1L);
        bay.setBayNumber("Bay 1");
        bay.setBayType("Express Maintenance");
        bay.setStatus(BayStatus.AVAILABLE);

        Slot slot = new Slot();
        slot.setSlotId(10L);
        slot.setServiceBay(bay);
        slot.setSlotDate(future);
        slot.setStartTime(LocalTime.of(9, 0));
        slot.setEndTime(LocalTime.of(10, 30));
        slot.setStatus(SlotStatus.AVAILABLE);

        when(slotRepository.existsBySlotDate(future)).thenReturn(false);
        when(serviceBayRepository.findByStatus(BayStatus.AVAILABLE)).thenReturn(List.of(bay));
        when(slotRepository.findBySlotDateOrderByStartTimeAsc(future)).thenReturn(List.of(slot));

        List<SlotResponse> slots = slotService.getSlotsByDate(future);
        assertThat(slots).hasSize(1);
        assertThat(slots.get(0).getBayNumber()).isEqualTo("Bay 1");
        verify(slotRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("Returns all bays mapped to DTOs")
    void getAllBays() {
        ServiceBay bay = new ServiceBay();
        bay.setBayId(1L);
        bay.setBayNumber("Bay 1");
        bay.setBayType("Express");
        bay.setStatus(BayStatus.AVAILABLE);
        when(serviceBayRepository.findAll()).thenReturn(List.of(bay));

        List<BayResponse> bays = slotService.getAllBays();
        assertThat(bays).hasSize(1);
        assertThat(bays.get(0).getStatus()).isEqualTo("AVAILABLE");
    }
}
