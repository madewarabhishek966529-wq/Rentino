package com.rentigo.api.dto;

import java.time.Instant;
import java.util.UUID;

public class BookingResponse {

    private UUID id;
    private UUID vehicleId;
    private Instant startAt;
    private Instant endAt;
    private String status;
    private Long totalPaise;
    private String currency;
    private String idempotencyKey;
    private Instant createdAt;

    public BookingResponse() {}

    public BookingResponse(UUID id, UUID vehicleId, Instant startAt, Instant endAt,
                           String status, Long totalPaise, String currency,
                           String idempotencyKey, Instant createdAt) {
        this.id = id;
        this.vehicleId = vehicleId;
        this.startAt = startAt;
        this.endAt = endAt;
        this.status = status;
        this.totalPaise = totalPaise;
        this.currency = currency;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getVehicleId() { return vehicleId; }
    public void setVehicleId(UUID vehicleId) { this.vehicleId = vehicleId; }
    public Instant getStartAt() { return startAt; }
    public void setStartAt(Instant startAt) { this.startAt = startAt; }
    public Instant getEndAt() { return endAt; }
    public void setEndAt(Instant endAt) { this.endAt = endAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getTotalPaise() { return totalPaise; }
    public void setTotalPaise(Long totalPaise) { this.totalPaise = totalPaise; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}