package com.rentigo.api.controller;

import com.rentigo.api.dto.BookingResponse;
import com.rentigo.api.dto.CreateBookingRequest;
import com.rentigo.api.dto.QuoteRequest;
import com.rentigo.api.dto.QuoteResponse;
import com.rentigo.api.service.BookingService;
import com.rentigo.api.service.QuoteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class BookingController {

    private final QuoteService quoteService;
    private final BookingService bookingService;

    public BookingController(QuoteService quoteService, BookingService bookingService) {
        this.quoteService = quoteService;
        this.bookingService = bookingService;
    }

    @PostMapping("/quotes")
    public ResponseEntity<QuoteResponse> createQuote(@RequestBody QuoteRequest request) {
        QuoteResponse quote = quoteService.createQuote(request);
        return ResponseEntity.ok(quote);
    }

    @PostMapping("/bookings")
    public ResponseEntity<BookingResponse> createBooking(@AuthenticationPrincipal UserDetails userDetails,
                                                         @RequestBody CreateBookingRequest request) {
        UUID customerId = UUID.fromString(userDetails.getUsername());
        BookingResponse booking = bookingService.createBooking(customerId, request);
        return ResponseEntity.ok(booking);
    }

    @GetMapping("/bookings/{bookingId}")
    public ResponseEntity<BookingResponse> getBooking(@PathVariable UUID bookingId) {
        BookingResponse booking = bookingService.getBooking(bookingId);
        return ResponseEntity.ok(booking);
    }
}