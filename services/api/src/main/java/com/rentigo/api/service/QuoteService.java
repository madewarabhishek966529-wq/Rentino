package com.rentigo.api.service;

import com.rentigo.api.dto.QuoteRequest;
import com.rentigo.api.dto.QuoteResponse;
import com.rentigo.api.entity.Vehicle;
import com.rentigo.api.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class QuoteService {

    private final VehicleRepository vehicleRepository;

    public QuoteService(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional(readOnly = true)
    public QuoteResponse createQuote(QuoteRequest request) {
        Vehicle vehicle = vehicleRepository.findById(request.getVehicleId())
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        if (vehicle.getListingStatus() != Vehicle.ListingStatus.ACTIVE) {
            throw new RuntimeException("Vehicle is not available for booking");
        }

        Instant startAt = request.getStartAt();
        Instant endAt = request.getEndAt();

        if (endAt.isBefore(startAt) || endAt.equals(startAt)) {
            throw new RuntimeException("End time must be after start time");
        }

        long hours = ChronoUnit.HOURS.between(startAt, endAt);
        long days = ChronoUnit.DAYS.between(startAt, endAt);
        if (days == 0 && hours > 0) days = 1;

        long pricePerDay = vehicle.getPricePerDayPaise();
        long subtotal = days * pricePerDay;

        // Service fee: 10% of subtotal
        long fees = subtotal / 10;
        // Tax: 18% GST on subtotal + fees
        long tax = (subtotal + fees) * 18 / 100;
        long deposit = vehicle.getSecurityDepositPaise();
        long total = subtotal + fees + tax + deposit;

        Instant expiresAt = Instant.now().plusSeconds(15 * 60); // 15 minute quote expiry

        List<QuoteResponse.PriceItemDto> items = new ArrayList<>();
        items.add(new QuoteResponse.PriceItemDto("Base rental", subtotal, "base"));
        items.add(new QuoteResponse.PriceItemDto("Service fee (10%)", fees, "fee"));
        items.add(new QuoteResponse.PriceItemDto("GST (18%)", tax, "tax"));
        items.add(new QuoteResponse.PriceItemDto("Security deposit", deposit, "deposit"));
        items.add(new QuoteResponse.PriceItemDto("Total", total, "total"));

        return new QuoteResponse(
            UUID.randomUUID(),
            vehicle.getId(),
            startAt,
            endAt,
            expiresAt,
            subtotal,
            fees,
            tax,
            0L,
            deposit,
            total,
            "INR",
            items
        );
    }
}