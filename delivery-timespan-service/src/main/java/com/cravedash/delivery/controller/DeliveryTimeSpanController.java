package com.cravedash.delivery.controller;

import com.cravedash.delivery.model.DeliveryTimeSpan;
import com.cravedash.delivery.service.DeliveryTimeSpanService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/delivery-timespan")
public class DeliveryTimeSpanController {

    private final DeliveryTimeSpanService service;

    public DeliveryTimeSpanController(DeliveryTimeSpanService service) {
        this.service = service;
    }

    @PostMapping("/calculate")
    public ResponseEntity<?> calculateTimeSpan(@RequestBody Map<String, Object> payload) {
        try {
            Long orderId = Long.valueOf(payload.get("orderId").toString());
            String orderNumber = payload.getOrDefault("orderNumber", "CRV-" + orderId).toString();
            double distanceKm = Double.parseDouble(payload.getOrDefault("distanceKm", 4.5).toString());
            int prepMinutes = Integer.parseInt(payload.getOrDefault("prepTimeMinutes", 15).toString());
            boolean isPeakHour = Boolean.parseBoolean(payload.getOrDefault("isPeakHour", false).toString());

            DeliveryTimeSpan result = service.calculateAndSaveTimeSpan(orderId, orderNumber, distanceKm, prepMinutes, isPeakHour);
            return ResponseEntity.status(HttpStatus.CREATED).body(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<?> getByOrderId(@PathVariable Long orderId) {
        try {
            return ResponseEntity.ok(service.getByOrderId(orderId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping
    public ResponseEntity<List<DeliveryTimeSpan>> getAll() {
        return ResponseEntity.ok(service.getAllTimeSpans());
    }

    @PutMapping("/order/{orderId}/delivered")
    public ResponseEntity<?> markDelivered(@PathVariable Long orderId) {
        try {
            return ResponseEntity.ok(service.markDelivered(orderId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "delivery-timespan-service"));
    }
}
