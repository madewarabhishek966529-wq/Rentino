package com.rentigo.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "pickup_return_inspections")
@Getter
@Setter
public class PickupReturnInspection {

    @Id
    @GeneratedValue
    @Column(columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private InspectionType inspectionType;

    @Column(name = "odometer_km")
    private Integer odometerKm;

    @Column(name = "fuel_level", length = 32)
    private String fuelLevel;

    @Column(columnDefinition = "text")
    private String notes;

    @Column(name = "photo_storage_keys", columnDefinition = "jsonb default '[]'::jsonb")
    private String photoStorageKeys = "[]";

    @Column(name = "completed_by", nullable = false)
    private UUID completedBy;

    @Column(nullable = false)
    private Instant completedAt = Instant.now();

    public enum InspectionType {
        PICKUP, RETURN
    }
}