package com.rentigo.api.controller;

import com.rentigo.api.dto.BookingResponse;
import com.rentigo.api.dto.CreateBookingRequest;
import com.rentigo.api.dto.QuoteRequest;
import com.rentigo.api.dto.QuoteResponse;
import com.rentigo.api.service.BookingService;
import com.rentigo.api.service.QuoteService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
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
    public ResponseEntity<QuoteResponse> createQuote(@Valid @RequestBody QuoteRequest request) {
        return ResponseEntity.ok(quoteService.createQuote(request));
    }

    @PostMapping("/bookings")
    public ResponseEntity<BookingResponse> createBooking(@AuthenticationPrincipal UserDetails userDetails,
                                                         @Valid @RequestBody CreateBookingRequest request) {
        return ResponseEntity.ok(bookingService.createBooking(userDetails.getUsername(), request));
    }

    @GetMapping("/bookings")
    public ResponseEntity<Page<BookingResponse>> getMyBookings(@AuthenticationPrincipal UserDetails userDetails,
                                                               @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(bookingService.getMyBookings(userDetails.getUsername(), pageable));
    }

    @GetMapping("/bookings/{bookingId}")
    public ResponseEntity<BookingResponse> getBooking(@AuthenticationPrincipal UserDetails userDetails,
                                                      @PathVariable UUID bookingId) {
        return ResponseEntity.ok(bookingService.getBooking(bookingId, userDetails.getUsername()));
    }

    @PostMapping("/bookings/{bookingId}/cancel")
    public ResponseEntity<Map<String, Object>> cancelBooking(@AuthenticationPrincipal UserDetails userDetails,
                                                             @PathVariable UUID bookingId) {
        return ResponseEntity.ok(bookingService.cancelBooking(bookingId, userDetails.getUsername()));
    }

    @PostMapping("/bookings/{bookingId}/pickup-confirmation")
    public ResponseEntity<BookingResponse> confirmPickup(@AuthenticationPrincipal UserDetails userDetails,
                                                         @PathVariable UUID bookingId) {
        return ResponseEntity.ok(bookingService.confirmPickup(bookingId, userDetails.getUsername()));
    }

    @PostMapping("/bookings/{bookingId}/return-confirmation")
    public ResponseEntity<BookingResponse> confirmReturn(@AuthenticationPrincipal UserDetails userDetails,
                                                         @PathVariable UUID bookingId) {
        return ResponseEntity.ok(bookingService.confirmReturn(bookingId, userDetails.getUsername()));
    }
}
