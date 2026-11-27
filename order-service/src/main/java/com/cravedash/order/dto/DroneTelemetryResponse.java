package com.cravedash.order.dto;

import com.cravedash.order.model.OrderStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DroneTelemetryResponse {
    private Long orderId;
    private String orderNumber;
    private String droneId;
    private String droneModel;
    private OrderStatus orderStatus;
    private double currentLatitude;
    private double currentLongitude;
    private double altitudeMeters;
    private double flightSpeedKmh;
    private int batteryPercentage;
    private String weatherCondition;
    private int estimatedMinutesRemaining;
    private List<DroneWaypoint> flightWaypoints = new ArrayList<>();
    private LocalDateTime timestamp;

    public DroneTelemetryResponse() {
        this.timestamp = LocalDateTime.now();
    }

    public static class DroneWaypoint {
        private String waypointName;
        private double latitude;
        private double longitude;
        private boolean reached;
        private String description;

        public DroneWaypoint() {}

        public DroneWaypoint(String waypointName, double latitude, double longitude, boolean reached, String description) {
            this.waypointName = waypointName;
            this.latitude = latitude;
            this.longitude = longitude;
            this.reached = reached;
            this.description = description;
        }

        public String getWaypointName() {
            return waypointName;
        }

        public void setWaypointName(String waypointName) {
            this.waypointName = waypointName;
        }

        public double getLatitude() {
            return latitude;
        }

        public void setLatitude(double latitude) {
            this.latitude = latitude;
        }

        public double getLongitude() {
            return longitude;
        }

        public void setLongitude(double longitude) {
            this.longitude = longitude;
        }

        public boolean isReached() {
            return reached;
        }

        public void setReached(boolean reached) {
            this.reached = reached;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public String getDroneId() {
        return droneId;
    }

    public void setDroneId(String droneId) {
        this.droneId = droneId;
    }

    public String getDroneModel() {
        return droneModel;
    }

    public void setDroneModel(String droneModel) {
        this.droneModel = droneModel;
    }

    public OrderStatus getOrderStatus() {
        return orderStatus;
    }

    public void setOrderStatus(OrderStatus orderStatus) {
        this.orderStatus = orderStatus;
    }

    public double getCurrentLatitude() {
        return currentLatitude;
    }

    public void setCurrentLatitude(double currentLatitude) {
        this.currentLatitude = currentLatitude;
    }

    public double getCurrentLongitude() {
        return currentLongitude;
    }

    public void setCurrentLongitude(double currentLongitude) {
        this.currentLongitude = currentLongitude;
    }

    public double getAltitudeMeters() {
        return altitudeMeters;
    }

    public void setAltitudeMeters(double altitudeMeters) {
        this.altitudeMeters = altitudeMeters;
    }

    public double getFlightSpeedKmh() {
        return flightSpeedKmh;
    }

    public void setFlightSpeedKmh(double flightSpeedKmh) {
        this.flightSpeedKmh = flightSpeedKmh;
    }

    public int getBatteryPercentage() {
        return batteryPercentage;
    }

    public void setBatteryPercentage(int batteryPercentage) {
        this.batteryPercentage = batteryPercentage;
    }

    public String getWeatherCondition() {
        return weatherCondition;
    }

    public void setWeatherCondition(String weatherCondition) {
        this.weatherCondition = weatherCondition;
    }

    public int getEstimatedMinutesRemaining() {
        return estimatedMinutesRemaining;
    }

    public void setEstimatedMinutesRemaining(int estimatedMinutesRemaining) {
        this.estimatedMinutesRemaining = estimatedMinutesRemaining;
    }

    public List<DroneWaypoint> getFlightWaypoints() {
        return flightWaypoints;
    }

    public void setFlightWaypoints(List<DroneWaypoint> flightWaypoints) {
        this.flightWaypoints = flightWaypoints;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
