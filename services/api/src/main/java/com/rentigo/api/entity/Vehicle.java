package com.rentigo.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "vehicles")
@Getter
@Setter
public class Vehicle {

    @Id
    @GeneratedValue
    @Column(columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false)
    private String make;

    @Column(nullable = false)
    private String model;

    @Column(name = "variant")
    private String variant;

    @Column(name = "registration_number_encrypted")
    private String registrationNumberEncrypted;

    @Column(nullable = false)
    private String vehicleType;

    @Column(nullable = false)
    private String transmission;

    @Column(nullable = false)
    private String fuelType;

    @Column(nullable = false)
    private Integer seats;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false, columnDefinition = "text")
    private String pickupAddress;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "price_per_day_paise", nullable = false)
    private Long pricePerDayPaise;

    @Column(name = "security_deposit_paise", nullable = false)
    private Long securityDepositPaise = 0L;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ListingStatus listingStatus = ListingStatus.DRAFT;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @UpdateTimestamp
    private Instant updatedAt;

    public enum ListingStatus {
        DRAFT, PENDING_REVIEW, ACTIVE, REJECTED, SUSPENDED, ARCHIVED
    }
}