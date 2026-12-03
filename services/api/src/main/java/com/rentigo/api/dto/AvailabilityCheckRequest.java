package com.rentigo.api.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public class AvailabilityCheckRequest {

    @NotNull
    private UUID vehicleId;

    @NotNull
    @FutureOrPresent
    private Instant startAt;

    @NotNull
    @FutureOrPresent
    private Instant endAt;

    public UUID getVehicleId() { return vehicleId; }
    public void setVehicleId(UUID vehicleId) { this.vehicleId = vehicleId; }
    public Instant getStartAt() { return startAt; }
    public void setStartAt(Instant startAt) { this.startAt = startAt; }
    public Instant getEndAt() { return endAt; }
    public void setEndAt(Instant endAt) { this.endAt = endAt; }
}