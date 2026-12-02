package com.rentigo.api.service;

import com.rentigo.api.dto.AvailabilityCheckRequest;
import com.rentigo.api.dto.AvailabilityCheckResponse;
import com.rentigo.api.entity.Booking;
import com.rentigo.api.entity.VehicleBlackout;
import com.rentigo.api.repository.BookingRepository;
import com.rentigo.api.repository.VehicleBlackoutRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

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

        List<Booking> conflictingBookings = bookingRepository.findConflictingBookings(
            vehicleId, startsAt, endsAt
        );

        List<VehicleBlackout> conflictingBlackouts = blackoutRepository.findOverlapping(
            vehicleId, startsAt, endsAt
        );

        List<AvailabilityCheckResponse.ConflictSlot> conflicts = conflictingBookings.stream()
            .map(b -> new AvailabilityCheckResponse.ConflictSlot(
                b.getReservedStartsAt(), b.getReservedEndsAt(), "Booking: " + b.getStatus()
            ))
            .collect(Collectors.toList());

        conflicts.addAll(conflictingBlackouts.stream()
            .map(b -> new AvailabilityCheckResponse.ConflictSlot(
                b.getStartsAt(), b.getEndsAt(), "Blackout: " + b.getReason()
            ))
            .collect(Collectors.toList()));

        boolean available = conflicts.isEmpty();

        return new AvailabilityCheckResponse(available, conflicts);
    }
}