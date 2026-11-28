package com.cravedash.delivery.service;

import com.cravedash.delivery.model.DeliveryTimeSpan;
import com.cravedash.delivery.repository.DeliveryTimeSpanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class DeliveryTimeSpanService {

    private final DeliveryTimeSpanRepository repository;

    public DeliveryTimeSpanService(DeliveryTimeSpanRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public DeliveryTimeSpan calculateAndSaveTimeSpan(Long orderId, String orderNumber, double distanceKm, int prepTimeMinutes, boolean isPeakHour) {
        if (distanceKm < 0) {
            throw new IllegalArgumentException("Distance cannot be negative");
        }
        int prep = prepTimeMinutes > 0 ? prepTimeMinutes : 15;
        int transit = Math.max(5, (int) Math.ceil(distanceKm * 3.5)); // ~3.5 mins per km
        int buffer = isPeakHour ? 10 : 5;
        int totalMinutes = prep + transit + buffer;

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime etaStart = now.plusMinutes(totalMinutes - 5);
        LocalDateTime etaEnd = now.plusMinutes(totalMinutes + 5);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");
        String window = etaStart.format(fmt) + " - " + etaEnd.format(fmt);

        String sla = totalMinutes <= 25 ? "EXPRESS" : (totalMinutes <= 45 ? "ON_TIME" : "DELAYED");

        DeliveryTimeSpan span = repository.findByOrderId(orderId).orElse(new DeliveryTimeSpan());
        span.setOrderId(orderId);
        span.setOrderNumber(orderNumber != null ? orderNumber : "CRV-" + orderId);
        span.setDistanceKm(distanceKm);
        span.setPrepTimeMinutes(prep);
        span.setTransitTimeMinutes(transit);
        span.setBufferMinutes(buffer);
        span.setTotalEstimatedMinutes(totalMinutes);
        span.setDeliveryWindow(window);
        span.setSlaStatus(sla);
        span.setEstimatedArrivalTime(now.plusMinutes(totalMinutes));

        return repository.save(span);
    }

    public DeliveryTimeSpan getByOrderId(Long orderId) {
        return repository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Delivery time span not found for orderId: " + orderId));
    }

    public List<DeliveryTimeSpan> getAllTimeSpans() {
        return repository.findAll();
    }

    @Transactional
    public DeliveryTimeSpan markDelivered(Long orderId) {
        DeliveryTimeSpan span = getByOrderId(orderId);
        span.setActualDeliveredTime(LocalDateTime.now());
        if (span.getActualDeliveredTime().isAfter(span.getEstimatedArrivalTime())) {
            span.setSlaStatus("DELAYED");
        } else {
            span.setSlaStatus("ON_TIME");
        }
        return repository.save(span);
    }
}
