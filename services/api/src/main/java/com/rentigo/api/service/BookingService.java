package com.rentigo.api.service;

import com.rentigo.api.common.ApiException;
import com.rentigo.api.dto.BookingResponse;
import com.rentigo.api.dto.CreateBookingRequest;
import com.rentigo.api.dto.QuoteResponse;
import com.rentigo.api.entity.Booking;
import com.rentigo.api.entity.BookingPriceItem;
import com.rentigo.api.entity.Quote;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.UserRole.Role;
import com.rentigo.api.entity.Vehicle;
import com.rentigo.api.repository.BookingPriceItemRepository;
import com.rentigo.api.repository.BookingRepository;
import com.rentigo.api.repository.QuoteRepository;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.UserRoleRepository;
import com.rentigo.api.repository.VehicleBlackoutRepository;
import com.rentigo.api.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class BookingService {

    private static final long BUFFER_SECONDS = 60 * 60L;

    private static final Map<String, Set<String>> LEGAL_TRANSITIONS = Map.of(
            "DRAFT", Set.of("PENDING_PAYMENT", "CANCELLED", "EXPIRED"),
            "PENDING_PAYMENT", Set.of("CONFIRMED", "PAYMENT_FAILED", "CANCELLED", "EXPIRED"),
            "CONFIRMED", Set.of("ACTIVE", "CANCELLED", "NO_SHOW", "REFUND_PENDING"),
            "ACTIVE", Set.of("COMPLETED", "DISPUTED"),
            "COMPLETED", Set.of("DISPUTED", "REFUND_PENDING"),
            "REFUND_PENDING", Set.of("REFUNDED")
    );

    private final BookingRepository bookingRepository;
    private final QuoteRepository quoteRepository;
    private final VehicleRepository vehicleRepository;
    private final VehicleBlackoutRepository blackoutRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final BookingPriceItemRepository priceItemRepository;
    private final AuditService auditService;

    public BookingService(BookingRepository bookingRepository,
                          QuoteRepository quoteRepository,
                          VehicleRepository vehicleRepository,
                          VehicleBlackoutRepository blackoutRepository,
                          UserRepository userRepository,
                          UserRoleRepository userRoleRepository,
                          BookingPriceItemRepository priceItemRepository,
                          AuditService auditService) {
        this.bookingRepository = bookingRepository;
        this.quoteRepository = quoteRepository;
        this.vehicleRepository = vehicleRepository;
        this.blackoutRepository = blackoutRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.priceItemRepository = priceItemRepository;
        this.auditService = auditService;
    }

    @Transactional
    public BookingResponse createBooking(String customerEmail, CreateBookingRequest request) {
        User customer = getUserByEmail(customerEmail);

        var existing = bookingRepository.findByCustomerIdAndIdempotencyKey(customer.getId(), request.getIdempotencyKey());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        Quote quote = quoteRepository.findById(request.getQuoteId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "QUOTE_NOT_FOUND", "Quote not found"));

        if (quote.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "QUOTE_EXPIRED", "Quote has expired; request a new quote");
        }

        // Lock vehicle row inside transaction to prevent concurrent double booking
        Vehicle vehicle = vehicleRepository.findByIdForUpdate(quote.getVehicle().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "VEHICLE_NOT_FOUND", "Vehicle not found"));

        if (vehicle.getListingStatus() != Vehicle.ListingStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "VEHICLE_UNAVAILABLE", "Vehicle is no longer active");
        }

        Instant reservedStartsAt = quote.getStartsAt().minusSeconds(BUFFER_SECONDS);
        Instant reservedEndsAt = quote.getEndsAt().plusSeconds(BUFFER_SECONDS);

        if (!bookingRepository.findConflictingBookings(vehicle.getId(), reservedStartsAt, reservedEndsAt).isEmpty()
                || !blackoutRepository.findOverlapping(vehicle.getId(), quote.getStartsAt(), quote.getEndsAt()).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "AVAILABILITY_CONFLICT", "Vehicle is no longer available for this time window");
        }

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setVehicle(vehicle);
        booking.setStartsAt(quote.getStartsAt());
        booking.setEndsAt(quote.getEndsAt());
        booking.setReservedStartsAt(reservedStartsAt);
        booking.setReservedEndsAt(reservedEndsAt);
        booking.setStatus("PENDING_PAYMENT");
        booking.setCurrency(quote.getCurrency());
        booking.setSubtotalPaise(quote.getSubtotalPaise());
        booking.setFeesPaise(quote.getFeesPaise());
        booking.setTaxPaise(quote.getTaxPaise());
        booking.setDiscountPaise(quote.getDiscountPaise());
        booking.setDepositPaise(quote.getDepositPaise());
        booking.setTotalPaise(quote.getTotalPaise());
        booking.setPolicySnapshot(quote.getPolicySnapshot());
        booking.setIdempotencyKey(request.getIdempotencyKey());
        booking = bookingRepository.save(booking);

        savePriceItem(booking, "Base rental", quote.getSubtotalPaise(), "base");
        savePriceItem(booking, "Service fee", quote.getFeesPaise(), "fee");
        savePriceItem(booking, "GST", quote.getTaxPaise(), "tax");
        savePriceItem(booking, "Security deposit", quote.getDepositPaise(), "deposit");

        auditService.logAction(customer.getId(), "BOOKING_CREATED", "BOOKING", booking.getId(), "{}");
        // Save price items
        // In full implementation, these come from the quote
        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> getMyBookings(String customerEmail, Pageable pageable) {
        User customer = getUserByEmail(customerEmail);
        return bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> getOwnerBookings(String ownerEmail, Pageable pageable) {
        User owner = getUserByEmail(ownerEmail);
        return bookingRepository.findByVehicleOwnerIdOrderByCreatedAtDesc(owner.getId(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(UUID bookingId, String requesterEmail) {
        Booking booking = getBookingWithAccessCheck(bookingId, requesterEmail, true);
        return toResponse(booking);
    }

    @Transactional
    public Map<String, Object> cancelBooking(UUID bookingId, String requesterEmail) {
        Booking booking = getBookingWithAccessCheck(bookingId, requesterEmail, false);
        User actor = getUserByEmail(requesterEmail);

        long hoursUntilPickup = Duration.between(Instant.now(), booking.getStartsAt()).toHours();
        long estimatedRefundPaise;
        if ("PENDING_PAYMENT".equals(booking.getStatus()) || "DRAFT".equals(booking.getStatus())) {
            estimatedRefundPaise = 0L;
        } else if (hoursUntilPickup >= 24) {
            estimatedRefundPaise = booking.getSubtotalPaise() + booking.getTaxPaise() + booking.getDepositPaise();
        } else {
            estimatedRefundPaise = (booking.getSubtotalPaise() / 2) + booking.getDepositPaise();
        }

        transitionStatus(booking, "CANCELLED");
        bookingRepository.save(booking);
        auditService.logAction(actor.getId(), "BOOKING_CANCELLED", "BOOKING", bookingId,
                "{\"estimatedRefundPaise\":" + estimatedRefundPaise + "}");

        return Map.of(
                "bookingId", booking.getId(),
                "status", booking.getStatus(),
                "estimatedRefundPaise", estimatedRefundPaise,
                "currency", booking.getCurrency()
        );
    }

    @Transactional
    public BookingResponse confirmPickup(UUID bookingId, String requesterEmail) {
        Booking booking = getBookingWithAccessCheck(bookingId, requesterEmail, true);
        transitionStatus(booking, "ACTIVE");
        booking = bookingRepository.save(booking);
        return toResponse(booking);
    }

    @Transactional
    public BookingResponse confirmReturn(UUID bookingId, String requesterEmail) {
        Booking booking = getBookingWithAccessCheck(bookingId, requesterEmail, true);
        transitionStatus(booking, "COMPLETED");
        booking = bookingRepository.save(booking);
        return toResponse(booking);
    }

    public void transitionStatus(Booking booking, String targetStatus) {
        Set<String> allowed = LEGAL_TRANSITIONS.getOrDefault(booking.getStatus(), Set.of());
        if (!allowed.contains(targetStatus)) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATE_TRANSITION",
                    "Cannot transition booking from " + booking.getStatus() + " to " + targetStatus);
        }
        booking.setStatus(targetStatus);
    }

    private Booking getBookingWithAccessCheck(UUID bookingId, String requesterEmail, boolean allowOwner) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));
        User requester = getUserByEmail(requesterEmail);
        boolean isCustomer = booking.getCustomer().getId().equals(requester.getId());
        boolean isOwner = allowOwner && booking.getVehicle().getOwner().getId().equals(requester.getId());
        boolean isAdmin = userRoleRepository.findRolesByUserId(requester.getId()).contains(Role.ADMIN);
        if (!isCustomer && !isOwner && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized to access this booking");
        }
        return booking;
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
    }

    private void savePriceItem(Booking booking, String label, Long amount, String itemType) {
        BookingPriceItem item = new BookingPriceItem();
        item.setBooking(booking);
        item.setLabel(label);
        item.setAmountPaise(amount != null ? amount : 0L);
        item.setItemType(itemType);
        priceItemRepository.save(item);
    }

    private BookingResponse toResponse(Booking booking) {
        return new BookingResponse(
            booking.getId(),
            booking.getVehicle().getId(),
            booking.getStartsAt(),
            booking.getEndsAt(),
            booking.getStatus(),
            booking.getTotalPaise(),
            booking.getCurrency(),
            booking.getIdempotencyKey(),
            booking.getCreatedAt()
        );
    }
}