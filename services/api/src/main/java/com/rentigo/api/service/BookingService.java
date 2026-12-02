package com.rentigo.api.service;

import com.rentigo.api.dto.BookingResponse;
import com.rentigo.api.dto.CreateBookingRequest;
import com.rentigo.api.dto.QuoteResponse;
import com.rentigo.api.entity.Booking;
import com.rentigo.api.entity.BookingPriceItem;
import com.rentigo.api.entity.Vehicle;
import com.rentigo.api.repository.BookingPriceItemRepository;
import com.rentigo.api.repository.BookingRepository;
import com.rentigo.api.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final VehicleRepository vehicleRepository;
    private final BookingPriceItemRepository priceItemRepository;

    public BookingService(BookingRepository bookingRepository,
                          VehicleRepository vehicleRepository,
                          BookingPriceItemRepository priceItemRepository) {
        this.bookingRepository = bookingRepository;
        this.vehicleRepository = vehicleRepository;
        this.priceItemRepository = priceItemRepository;
    }

    @Transactional
    public BookingResponse createBooking(UUID customerId, CreateBookingRequest request) {
        // Idempotency: check if booking already exists for this customer + idempotency key
        var existing = bookingRepository.findByCustomerIdAndIdempotencyKey(customerId, request.getIdempotencyKey());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        // In a full implementation, we'd look up the quote and validate it hasn't expired
        // For now, create a DRAFT booking
        Vehicle vehicle = vehicleRepository.findById(request.getQuoteId()) // quoteId used as vehicle reference for simplicity
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        Booking booking = new Booking();
        booking.setCustomer(null); // Will be set when we have user lookup
        booking.setVehicle(vehicle);
        booking.setStartAt(Instant.now());
        booking.setEndAt(Instant.now().plusSeconds(86400));
        booking.setReservedStartsAt(Instant.now());
        booking.setReservedEndsAt(Instant.now().plusSeconds(86400));
        booking.setStatus("DRAFT");
        booking.setCurrency("INR");
        booking.setSubtotalPaise(0L);
        booking.setTotalPaise(0L);
        booking.setPolicySnapshot("{}");
        booking.setIdempotencyKey(request.getIdempotencyKey());

        booking = bookingRepository.save(booking);

        // Save price items
        // In full implementation, these come from the quote
        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));
        return toResponse(booking);
    }

    private BookingResponse toResponse(Booking booking) {
        return new BookingResponse(
            booking.getId(),
            booking.getVehicle().getId(),
            booking.getStartAt(),
            booking.getEndAt(),
            booking.getStatus(),
            booking.getTotalPaise(),
            booking.getCurrency(),
            booking.getIdempotencyKey(),
            booking.getCreatedAt()
        );
    }
}