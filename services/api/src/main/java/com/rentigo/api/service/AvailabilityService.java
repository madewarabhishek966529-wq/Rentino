package com.rentigo.api.service;

import com.rentigo.api.common.ApiException;
import com.rentigo.api.dto.AvailabilityCheckRequest;
import com.rentigo.api.dto.AvailabilityCheckResponse;
import com.rentigo.api.entity.Booking;
import com.rentigo.api.entity.VehicleBlackout;
import com.rentigo.api.repository.BookingRepository;
import com.rentigo.api.repository.VehicleBlackoutRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AvailabilityService {

    private final BookingRepository bookingRepository;
    private final VehicleBlackoutRepository blackoutRepository;

    public AvailabilityService(BookingRepository bookingRepository,
                               VehicleBlackoutRepository blackoutRepository) {
        this.bookingRepository = bookingRepository;
        this.blackoutRepository = blackoutRepository;
    }

    @Transactional(readOnly = true)
    public AvailabilityCheckResponse checkAvailability(AvailabilityCheckRequest request) {
        UUID vehicleId = request.getVehicleId();
        Instant startsAt = request.getStartAt();
        Instant endsAt = request.getEndAt();

        if (!endsAt.isAfter(startsAt)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "endAt must be after startAt");
        }

        List<Booking> conflictingBookings = bookingRepository.findConflictingBookings(
            vehicleId, startsAt, endsAt
        );

        List<VehicleBlackout> conflictingBlackouts = blackoutRepository.findOverlapping(
            vehicleId, startsAt, endsAt
        );

        List<AvailabilityCheckResponse.ConflictSlot> conflicts = new java.util.ArrayList<>(
                conflictingBookings.stream()
                        .map(b -> new AvailabilityCheckResponse.ConflictSlot(
                                b.getReservedStartsAt(), b.getReservedEndsAt(), "Booking: " + b.getStatus()
                        ))
                        .toList()
        );

        conflicts.addAll(conflictingBlackouts.stream()
            .map(b -> new AvailabilityCheckResponse.ConflictSlot(
                b.getStartsAt(), b.getEndsAt(), "Blackout: " + (b.getReason() != null ? b.getReason() : "Unavailable")
            ))
            .toList());

        return new AvailabilityCheckResponse(conflicts.isEmpty(), conflicts);
    }
}
