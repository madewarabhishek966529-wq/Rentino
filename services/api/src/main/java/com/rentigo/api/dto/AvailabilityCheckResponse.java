package com.rentigo.api.dto;

import java.time.Instant;
import java.util.List;

public class AvailabilityCheckResponse {

    private boolean available;
    private List<ConflictSlot> conflicts;

    public AvailabilityCheckResponse() {}

    public AvailabilityCheckResponse(boolean available, List<ConflictSlot> conflicts) {
        this.available = available;
        this.conflicts = conflicts;
    }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public List<ConflictSlot> getConflicts() { return conflicts; }
    public void setConflicts(List<ConflictSlot> conflicts) { this.conflicts = conflicts; }

    public static class ConflictSlot {
        private Instant startsAt;
        private Instant endsAt;
        private String reason;

        public ConflictSlot() {}

        public ConflictSlot(Instant startsAt, Instant endsAt, String reason) {
            this.startsAt = startsAt;
            this.endsAt = endsAt;
            this.reason = reason;
        }

        public Instant getStartsAt() { return startsAt; }
        public void setStartsAt(Instant startsAt) { this.startsAt = startsAt; }
        public Instant getEndsAt() { return endsAt; }
        public void setEndsAt(Instant endsAt) { this.endsAt = endsAt; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}