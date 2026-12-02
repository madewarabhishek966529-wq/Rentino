package com.rentigo.api.dto;

import java.util.List;
import java.util.UUID;

public class VehicleDto {

    private UUID id;
    private UUID ownerId;
    private String make;
    private String model;
    private String variant;
    private String vehicleType;
    private String transmission;
    private String fuelType;
    private Integer seats;
    private String city;
    private String pickupAddress;
    private Double latitude;
    private Double longitude;
    private Long pricePerDayPaise;
    private Long securityDepositPaise;
    private String listingStatus;
    private List<String> imageUrls;

    public VehicleDto() {}

    public VehicleDto(UUID id, UUID ownerId, String make, String model, String variant,
                      String vehicleType, String transmission, String fuelType, Integer seats,
                      String city, String pickupAddress, Double latitude, Double longitude,
                      Long pricePerDayPaise, Long securityDepositPaise, String listingStatus,
                      List<String> imageUrls) {
        this.id = id;
        this.ownerId = ownerId;
        this.make = make;
        this.model = model;
        this.variant = variant;
        this.vehicleType = vehicleType;
        this.transmission = transmission;
        this.fuelType = fuelType;
        this.seats = seats;
        this.city = city;
        this.pickupAddress = pickupAddress;
        this.latitude = latitude;
        this.longitude = longitude;
        this.pricePerDayPaise = pricePerDayPaise;
        this.securityDepositPaise = securityDepositPaise;
        this.listingStatus = listingStatus;
        this.imageUrls = imageUrls;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getOwnerId() { return ownerId; }
    public void setOwnerId(UUID ownerId) { this.ownerId = ownerId; }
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
    public String getListingStatus() { return listingStatus; }
    public void setListingStatus(String listingStatus) { this.listingStatus = listingStatus; }
    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }
}