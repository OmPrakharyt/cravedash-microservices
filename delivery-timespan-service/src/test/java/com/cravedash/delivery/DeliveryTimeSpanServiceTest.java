package com.cravedash.delivery;

import com.cravedash.delivery.model.DeliveryTimeSpan;
import com.cravedash.delivery.repository.DeliveryTimeSpanRepository;
import com.cravedash.delivery.service.DeliveryTimeSpanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DeliveryTimeSpanServiceTest {

    @Mock
    private DeliveryTimeSpanRepository repository;

    @InjectMocks
    private DeliveryTimeSpanService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testCalculateExpressTimeSpan() {
        when(repository.findByOrderId(101L)).thenReturn(Optional.empty());
        when(repository.save(any(DeliveryTimeSpan.class))).thenAnswer(i -> i.getArgument(0));

        DeliveryTimeSpan span = service.calculateAndSaveTimeSpan(101L, "CRV-101", 2.0, 10, false);

        assertNotNull(span);
        assertEquals(101L, span.getOrderId());
        assertEquals(10, span.getPrepTimeMinutes());
        assertEquals(7, span.getTransitTimeMinutes());
        assertEquals(5, span.getBufferMinutes());
        assertEquals(22, span.getTotalEstimatedMinutes());
        assertEquals("EXPRESS", span.getSlaStatus());
        assertNotNull(span.getDeliveryWindow());
    }

    @Test
    void testCalculatePeakHourTimeSpan() {
        when(repository.findByOrderId(102L)).thenReturn(Optional.empty());
        when(repository.save(any(DeliveryTimeSpan.class))).thenAnswer(i -> i.getArgument(0));

        DeliveryTimeSpan span = service.calculateAndSaveTimeSpan(102L, "CRV-102", 6.0, 15, true);

        assertEquals(15, span.getPrepTimeMinutes());
        assertEquals(21, span.getTransitTimeMinutes());
        assertEquals(10, span.getBufferMinutes());
        assertEquals(46, span.getTotalEstimatedMinutes());
        assertEquals("DELAYED", span.getSlaStatus());
    }

    @Test
    void testNegativeDistanceThrowsException() {
        assertThrows(IllegalArgumentException.class, () ->
                service.calculateAndSaveTimeSpan(103L, "CRV-103", -3.0, 15, false));
        verifyNoInteractions(repository);
    }
}
