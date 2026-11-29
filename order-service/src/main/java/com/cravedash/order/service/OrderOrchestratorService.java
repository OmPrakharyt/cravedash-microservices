package com.cravedash.order.service;

import com.cravedash.order.client.PaymentClient;
import com.cravedash.order.client.RestaurantClient;
import com.cravedash.order.dto.*;
import com.cravedash.order.model.Order;
import com.cravedash.order.model.OrderItem;
import com.cravedash.order.model.OrderStatus;
import com.cravedash.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OrderOrchestratorService {

    private final OrderRepository orderRepository;
    private final RestaurantClient restaurantClient;
    private final PaymentClient paymentClient;

    public OrderOrchestratorService(OrderRepository orderRepository,
                                    RestaurantClient restaurantClient,
                                    PaymentClient paymentClient) {
        this.orderRepository = orderRepository;
        this.restaurantClient = restaurantClient;
        this.paymentClient = paymentClient;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Cannot place order with empty cart");
        }
        int totalQty = request.getItems().stream()
                .mapToInt(i -> i.getQuantity() != null ? i.getQuantity() : 0)
                .sum();
        if (totalQty > 3) {
            throw new IllegalArgumentException("Maximum 3 items allowed per order");
        }

        // 1. Inter-service call: Restaurant Service item & inventory validation
        ValidateItemsRequest validateReq = new ValidateItemsRequest();
        validateReq.setRestaurantId(request.getRestaurantId());
        validateReq.setItems(request.getItems().stream()
                .map(item -> new ValidateItemsRequest.OrderItemDto(item.getMenuItemId(), item.getQuantity()))
                .collect(Collectors.toList()));

        ValidateItemsResponse validateResp;
        try {
            validateResp = restaurantClient.validateOrderItems(validateReq);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to communicate with Restaurant Service: " + e.getMessage());
        }

        if (validateResp == null || !validateResp.isValid()) {
            String errors = (validateResp != null && validateResp.getErrorMessages() != null)
                    ? String.join(", ", validateResp.getErrorMessages())
                    : "Menu item validation failed.";
            throw new IllegalArgumentException("Order validation failed: " + errors);
        }

        // 2. Initialize Order in PENDING state
        String orderNumber = "CRV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // Calculate Smart Promo Discount & Loyalty Cashback
        BigDecimal calculatedTotal = validateResp.getCalculatedTotal();
        BigDecimal discount = BigDecimal.ZERO;
        String promo = request.getPromoCode();

        if (promo != null && !promo.trim().isEmpty()) {
            String pUpper = promo.trim().toUpperCase();
            if ("CRAVE50".equals(pUpper)) {
                // 50% discount up to max $15.00
                discount = calculatedTotal.multiply(new java.math.BigDecimal("0.50")).setScale(2, java.math.RoundingMode.HALF_UP);
                if (discount.compareTo(new java.math.BigDecimal("15.00")) > 0) {
                    discount = new java.math.BigDecimal("15.00");
                }
            } else if ("WELCOME20".equals(pUpper)) {
                // 20% discount
                discount = calculatedTotal.multiply(new java.math.BigDecimal("0.20")).setScale(2, java.math.RoundingMode.HALF_UP);
            } else if ("FREEDELIVERY".equals(pUpper)) {
                // $5 flat off delivery
                discount = new java.math.BigDecimal("5.00");
            }
            if (discount.compareTo(calculatedTotal) >= 0) {
                discount = calculatedTotal.subtract(new java.math.BigDecimal("1.00"));
            }
        }

        BigDecimal finalAmount = calculatedTotal.subtract(discount).setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal cashback = finalAmount.multiply(new java.math.BigDecimal("0.05")).setScale(2, java.math.RoundingMode.HALF_UP);

        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setUserId(request.getUserId());
        order.setCustomerName(request.getCustomerName());
        order.setCustomerEmail(request.getCustomerEmail());
        order.setRestaurantId(request.getRestaurantId());
        order.setRestaurantName(validateResp.getRestaurantName());
        order.setTotalAmount(finalAmount);
        order.setDiscountAmount(discount);
        order.setPromoCode(promo != null ? promo.trim().toUpperCase() : null);
        order.setCashbackEarned(cashback);
        order.setStatus(OrderStatus.PENDING);
        order.setDeliveryAddress(request.getDeliveryAddress());

        for (ValidateItemsResponse.ValidatedItemInfo info : validateResp.getItems()) {
            OrderItem orderItem = new OrderItem();
            orderItem.setMenuItemId(info.getMenuItemId());
            orderItem.setItemName(info.getName());
            orderItem.setUnitPrice(info.getUnitPrice());
            orderItem.setQuantity(info.getQuantity());
            orderItem.setSubtotal(info.getSubtotal());
            order.addItem(orderItem);
        }

        Order pendingOrder = orderRepository.save(order);

        // 3. Inter-service call: Payment Service transaction authorization
        PaymentProcessRequest payReq = new PaymentProcessRequest(
                pendingOrder.getId(),
                request.getUserId(),
                pendingOrder.getTotalAmount(),
                request.getPaymentMethod(),
                "TXN-" + orderNumber
        );

        PaymentProcessResponse payResp;
        try {
            payResp = paymentClient.processPayment(payReq);
        } catch (Exception e) {
            pendingOrder.setStatus(OrderStatus.CANCELLED);
            pendingOrder.setFailureReason("Payment Service unreachable: " + e.getMessage());
            orderRepository.save(pendingOrder);
            throw new IllegalStateException("Payment processing failed: " + e.getMessage());
        }

        // 4. Update order state based on payment result
        if (payResp != null && payResp.isSuccess()) {
            pendingOrder.setStatus(OrderStatus.CONFIRMED);
            pendingOrder.setPaymentTransactionRef(payResp.getTransactionReference());
        } else {
            pendingOrder.setStatus(OrderStatus.CANCELLED);
            pendingOrder.setFailureReason(payResp != null ? payResp.getMessage() : "Payment rejected");
        }

        Order savedOrder = orderRepository.save(pendingOrder);
        return mapToOrderResponse(savedOrder);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        order.setStatus(newStatus);
        return mapToOrderResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("Cancellation reason is required");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot cancel an order that has already been DELIVERED");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Order is already CANCELLED");
        }

        // Dynamic Cancellation Surcharge based on order stage
        BigDecimal total = order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal rate;
        switch (order.getStatus()) {
            case PREPARING -> rate = new BigDecimal("0.25");         // 25% surcharge once kitchen starts preparing
            case OUT_FOR_DELIVERY -> rate = new BigDecimal("0.50");  // 50% surcharge once rider is dispatched
            default -> rate = new BigDecimal("0.10");                // 10% surcharge for PENDING / CONFIRMED
        }
        BigDecimal surcharge = total.multiply(rate).setScale(2, java.math.RoundingMode.HALF_UP);
        if (surcharge.compareTo(new BigDecimal("2.00")) < 0 && total.compareTo(new BigDecimal("2.00")) >= 0) {
            surcharge = new BigDecimal("2.00");
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason(reason.trim());
        order.setCancellationSurcharge(surcharge);
        order.setCancelledAt(LocalDateTime.now());
        order.setFailureReason("Cancelled by user: " + reason.trim() + " (Surcharge: " + surcharge + ")");

        return mapToOrderResponse(orderRepository.save(order));
    }

    public OrderResponse getOrderById(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        return mapToOrderResponse(order);
    }

    public List<OrderResponse> getOrdersByUserId(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::mapToOrderResponse)
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getOrdersByRestaurantId(Long restaurantId) {
        return orderRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId).stream()
                .map(this::mapToOrderResponse)
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(this::mapToOrderResponse)
                .collect(Collectors.toList());
    }

    public OrderTrackingResponse getOrderTracking(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

        OrderTrackingResponse tracking = new OrderTrackingResponse();
        tracking.setOrderId(order.getId());
        tracking.setOrderNumber(order.getOrderNumber());
        tracking.setStatus(order.getStatus());
        tracking.setRestaurantName(order.getRestaurantName());
        tracking.setDeliveryAddress(order.getDeliveryAddress());
        tracking.setDeliveryPartnerName("Abhinav Singh (Delivery Fleet)");
        tracking.setDeliveryPartnerPhone("+91-9876543212");
        tracking.setUpdatedAt(order.getUpdatedAt());

        // Dynamic step progression
        List<OrderTrackingResponse.TrackingStep> steps = new ArrayList<>();
        OrderStatus st = order.getStatus();

        boolean isConfirmed = st == OrderStatus.CONFIRMED || st == OrderStatus.PREPARING || st == OrderStatus.OUT_FOR_DELIVERY || st == OrderStatus.DELIVERED;
        boolean isPreparing = st == OrderStatus.PREPARING || st == OrderStatus.OUT_FOR_DELIVERY || st == OrderStatus.DELIVERED;
        boolean isOut = st == OrderStatus.OUT_FOR_DELIVERY || st == OrderStatus.DELIVERED;
        boolean isDelivered = st == OrderStatus.DELIVERED;

        steps.add(new OrderTrackingResponse.TrackingStep("CONFIRMED", "Order Confirmed", "Restaurant received order & payment authorized", isConfirmed, st == OrderStatus.CONFIRMED));
        steps.add(new OrderTrackingResponse.TrackingStep("PREPARING", "Kitchen Preparing", "Chef is crafting your fresh meal", isPreparing, st == OrderStatus.PREPARING));
        steps.add(new OrderTrackingResponse.TrackingStep("OUT_FOR_DELIVERY", "Out for Delivery", "Rider Abhinav is en route to your address", isOut, st == OrderStatus.OUT_FOR_DELIVERY));
        steps.add(new OrderTrackingResponse.TrackingStep("DELIVERED", "Delivered", "Enjoy your hot gourmet meal!", isDelivered, st == OrderStatus.DELIVERED));

        int etaMinutes;
        switch (st) {
            case PENDING -> etaMinutes = 35;
            case CONFIRMED -> etaMinutes = 30;
            case PREPARING -> etaMinutes = 20;
            case OUT_FOR_DELIVERY -> etaMinutes = 10;
            case DELIVERED -> etaMinutes = 0;
            default -> etaMinutes = -1;
        }

        tracking.setEstimatedDeliveryMinutes(etaMinutes);
        tracking.setSteps(steps);
        return tracking;
    }

    public DroneTelemetryResponse getDroneTelemetry(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

        DroneTelemetryResponse telemetry = new DroneTelemetryResponse();
        telemetry.setOrderId(order.getId());
        telemetry.setOrderNumber(order.getOrderNumber());
        telemetry.setOrderStatus(order.getStatus());
        telemetry.setDroneId("DRV-AERO-07");
        telemetry.setDroneModel("CraveWings Autonomous HexaCopter Mk-IV");

        OrderStatus st = order.getStatus();
        switch (st) {
            case PENDING, CONFIRMED -> {
                telemetry.setCurrentLatitude(12.9716);
                telemetry.setCurrentLongitude(77.5946);
                telemetry.setAltitudeMeters(0.0);
                telemetry.setFlightSpeedKmh(0.0);
                telemetry.setBatteryPercentage(100);
                telemetry.setWeatherCondition("CALM & CLEAR (Wind 4 km/h)");
                telemetry.setEstimatedMinutesRemaining(25);
            }
            case PREPARING -> {
                telemetry.setCurrentLatitude(12.9725);
                telemetry.setCurrentLongitude(77.5955);
                telemetry.setAltitudeMeters(15.0);
                telemetry.setFlightSpeedKmh(8.5);
                telemetry.setBatteryPercentage(98);
                telemetry.setWeatherCondition("OPTIMAL (Air Corridor Verified)");
                telemetry.setEstimatedMinutesRemaining(18);
            }
            case OUT_FOR_DELIVERY -> {
                telemetry.setCurrentLatitude(12.9785);
                telemetry.setCurrentLongitude(77.6012);
                telemetry.setAltitudeMeters(68.0);
                telemetry.setFlightSpeedKmh(44.2);
                telemetry.setBatteryPercentage(86);
                telemetry.setWeatherCondition("EXCELLENT (Wind 6 km/h, Visibility 10km)");
                telemetry.setEstimatedMinutesRemaining(7);
            }
            case DELIVERED -> {
                telemetry.setCurrentLatitude(12.9850);
                telemetry.setCurrentLongitude(77.6080);
                telemetry.setAltitudeMeters(0.0);
                telemetry.setFlightSpeedKmh(0.0);
                telemetry.setBatteryPercentage(78);
                telemetry.setWeatherCondition("DELIVERY COMPLETE (Touchdown Confirmed)");
                telemetry.setEstimatedMinutesRemaining(0);
            }
            default -> {
                telemetry.setCurrentLatitude(12.9716);
                telemetry.setCurrentLongitude(77.5946);
                telemetry.setAltitudeMeters(0.0);
                telemetry.setFlightSpeedKmh(0.0);
                telemetry.setBatteryPercentage(100);
                telemetry.setWeatherCondition("STANDBY / CANCELLED");
                telemetry.setEstimatedMinutesRemaining(-1);
            }
        }

        List<DroneTelemetryResponse.DroneWaypoint> waypoints = new ArrayList<>();
        boolean isPrep = st == OrderStatus.PREPARING || st == OrderStatus.OUT_FOR_DELIVERY || st == OrderStatus.DELIVERED;
        boolean isOut = st == OrderStatus.OUT_FOR_DELIVERY || st == OrderStatus.DELIVERED;
        boolean isDel = st == OrderStatus.DELIVERED;

        waypoints.add(new DroneTelemetryResponse.DroneWaypoint("WP-1: Kitchen Launchpad Dock", 12.9716, 77.5946, true, "Payload secured in temperature-regulated cargo bay"));
        waypoints.add(new DroneTelemetryResponse.DroneWaypoint("WP-2: Urban Skyway Entry (Altitude 65m)", 12.9740, 77.5975, isPrep, "Geo-fence clear, air traffic clearance granted"));
        waypoints.add(new DroneTelemetryResponse.DroneWaypoint("WP-3: Residential Approach Vector", 12.9810, 77.6040, isOut, "Descent beacon locked onto customer address"));
        waypoints.add(new DroneTelemetryResponse.DroneWaypoint("WP-4: Customer Porch Landing Zone", 12.9850, 77.6080, isDel, "Autonomous LIDAR obstacle avoidance & package release"));

        telemetry.setFlightWaypoints(waypoints);
        return telemetry;
    }

    public OrderResponse mapToOrderResponse(Order order) {
        OrderResponse resp = new OrderResponse();
        resp.setId(order.getId());
        resp.setOrderNumber(order.getOrderNumber());
        resp.setUserId(order.getUserId());
        resp.setCustomerName(order.getCustomerName());
        resp.setCustomerEmail(order.getCustomerEmail());
        resp.setRestaurantId(order.getRestaurantId());
        resp.setRestaurantName(order.getRestaurantName());
        resp.setTotalAmount(order.getTotalAmount());
        resp.setDiscountAmount(order.getDiscountAmount());
        resp.setPromoCode(order.getPromoCode());
        resp.setCashbackEarned(order.getCashbackEarned());
        resp.setStatus(order.getStatus());
        resp.setDeliveryAddress(order.getDeliveryAddress());
        resp.setPaymentTransactionRef(order.getPaymentTransactionRef());
        resp.setFailureReason(order.getFailureReason());
        resp.setCancellationReason(order.getCancellationReason());
        resp.setCancellationSurcharge(order.getCancellationSurcharge());
        resp.setCancelledAt(order.getCancelledAt());
        resp.setCreatedAt(order.getCreatedAt());

        if (order.getItems() != null) {
            resp.setItems(order.getItems().stream()
                    .map(item -> new OrderResponse.OrderItemDetail(
                            item.getMenuItemId(),
                            item.getItemName(),
                            item.getUnitPrice(),
                            item.getQuantity(),
                            item.getSubtotal()
                    ))
                    .collect(Collectors.toList()));
        }

        return resp;
    }
}
