package com.rentigo.api.service;

import com.rentigo.api.common.ApiException;
import com.rentigo.api.dto.AvailabilityCheckRequest;
import com.rentigo.api.dto.QuoteRequest;
import com.rentigo.api.dto.QuoteResponse;
import com.rentigo.api.entity.Quote;
import com.rentigo.api.entity.Vehicle;
import com.rentigo.api.repository.QuoteRepository;
import com.rentigo.api.repository.VehicleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class QuoteService {

    public static final String DEFAULT_POLICY_JSON =
            "{\"freeCancelHoursBeforePickup\":24,\"kmLimitPerDay\":250,\"fuelPolicy\":\"SAME_TO_SAME\",\"bufferMinutes\":60}";

    private final VehicleRepository vehicleRepository;
    private final QuoteRepository quoteRepository;
    private final AvailabilityService availabilityService;

    public QuoteService(VehicleRepository vehicleRepository,
                        QuoteRepository quoteRepository,
                        AvailabilityService availabilityService) {
        this.vehicleRepository = vehicleRepository;
        this.quoteRepository = quoteRepository;
        this.availabilityService = availabilityService;
    }

    @Transactional
    public QuoteResponse createQuote(QuoteRequest request) {
        Vehicle vehicle = vehicleRepository.findById(request.getVehicleId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "VEHICLE_NOT_FOUND", "Vehicle not found"));

        if (vehicle.getListingStatus() != Vehicle.ListingStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VEHICLE_UNAVAILABLE", "Vehicle is not available for booking");
        }

        Instant startAt = request.getStartAt();
        Instant endAt = request.getEndAt();
        if (!endAt.isAfter(startAt)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "End time must be after start time");
        }

        AvailabilityCheckRequest availReq = new AvailabilityCheckRequest();
        availReq.setVehicleId(vehicle.getId());
        availReq.setStartAt(startAt);
        availReq.setEndAt(endAt);
        if (!availabilityService.checkAvailability(availReq).isAvailable()) {
            throw new ApiException(HttpStatus.CONFLICT, "AVAILABILITY_CONFLICT", "Vehicle is unavailable for the selected window");
        }

        long minutes = Duration.between(startAt, endAt).toMinutes();
        long days = Math.max(1L, (minutes + 1439) / 1440);

        long subtotal = days * vehicle.getPricePerDayPaise();
        long fees = Math.round(subtotal * 0.10);
        long tax = Math.round((subtotal + fees) * 0.18);
        long deposit = vehicle.getSecurityDepositPaise();
        long total = subtotal + fees + tax + deposit;
        Instant expiresAt = Instant.now().plusSeconds(15 * 60);

        Quote quote = new Quote();
        quote.setVehicle(vehicle);
        quote.setStartsAt(startAt);
        quote.setEndsAt(endAt);
        quote.setCurrency("INR");
        quote.setSubtotalPaise(subtotal);
        quote.setFeesPaise(fees);
        quote.setTaxPaise(tax);
        quote.setDiscountPaise(0L);
        quote.setDepositPaise(deposit);
        quote.setTotalPaise(total);
        quote.setPolicySnapshot(DEFAULT_POLICY_JSON);
        quote.setExpiresAt(expiresAt);
        quote = quoteRepository.save(quote);

        List<QuoteResponse.PriceItemDto> items = List.of(
                new QuoteResponse.PriceItemDto("Base rental (" + days + (days == 1 ? " day)" : " days)"), subtotal, "base"),
                new QuoteResponse.PriceItemDto("Platform service fee (10%)", fees, "fee"),
                new QuoteResponse.PriceItemDto("GST (18%)", tax, "tax"),
                new QuoteResponse.PriceItemDto("Refundable security deposit", deposit, "deposit"),
                new QuoteResponse.PriceItemDto("Total due", total, "total")
        );

        return new QuoteResponse(
                quote.getId(),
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
