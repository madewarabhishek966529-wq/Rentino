package com.rentigo.api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class UpdateVehicleRequest {

    @Size(max = 80)
    private String make;

    @Size(max = 100)
    private String model;

    @Size(max = 100)
    private String variant;

    @Size(max = 40)
    private String vehicleType;

    @Size(max = 24)
    private String transmission;

    @Size(max = 24)
    private String fuelType;

    @Min(1)
    @Max(20)
    private Integer seats;

    @Size(max = 100)
    private String city;

    private String pickupAddress;

    private Double latitude;
    private Double longitude;

    @Min(0)
    private Long pricePerDayPaise;

    @Min(0)
    private Long securityDepositPaise;

    public String getMake() { return make; }
    public void setMake(String make) { this.make = make; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getVariant() { return variant; }
    public void setVariant(String variant) { this.variant = variant; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    public String getTransmission() { return transmission; }
    public void setTransmission(String transmission) { this.transmission = transmission; }
    public String getFuelType() { return fuelType; }
    public void setFuelType(String fuelType) { this.fuelType = fuelType; }
    public Integer getSeats() { return seats; }
    public void setSeats(Integer seats) { this.seats = seats; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getPickupAddress() { return pickupAddress; }
    public void setPickupAddress(String pickupAddress) { this.pickupAddress = pickupAddress; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public Long getPricePerDayPaise() { return pricePerDayPaise; }
    public void setPricePerDayPaise(Long pricePerDayPaise) { this.pricePerDayPaise = pricePerDayPaise; }
    public Long getSecurityDepositPaise() { return securityDepositPaise; }
    public void setSecurityDepositPaise(Long securityDepositPaise) { this.securityDepositPaise = securityDepositPaise; }
}