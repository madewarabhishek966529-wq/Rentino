package com.rentigo.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rentigo.api.common.ApiException;
import com.rentigo.api.dto.AvailabilityCheckRequest;
import com.rentigo.api.dto.CreateBookingRequest;
import com.rentigo.api.dto.QuoteRequest;
import com.rentigo.api.entity.Booking;
import com.rentigo.api.entity.Payment;
import com.rentigo.api.entity.Quote;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.UserRole.Role;
import com.rentigo.api.entity.Vehicle;
import com.rentigo.api.repository.*;
import com.rentigo.api.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingAndPaymentServiceTest {

    @Mock private VehicleRepository vehicleRepository;
    @Mock private QuoteRepository quoteRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private VehicleBlackoutRepository blackoutRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private BookingPriceItemRepository priceItemRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private PaymentWebhookEventRepository webhookEventRepository;
    @Mock private RefundRepository refundRepository;
    @Mock private AuditService auditService;

    private AvailabilityService availabilityService;
    private QuoteService quoteService;
    private BookingService bookingService;
    private PaymentService paymentService;

    private final String webhookSecret = "test_webhook_secret_key";

    @BeforeEach
    void setUp() {
        availabilityService = new AvailabilityService(bookingRepository, blackoutRepository);
        quoteService = new QuoteService(vehicleRepository, quoteRepository, availabilityService);
        bookingService = new BookingService(
                bookingRepository, quoteRepository, vehicleRepository, blackoutRepository,
                userRepository, userRoleRepository, priceItemRepository, auditService);
        paymentService = new PaymentService(
                paymentRepository, bookingRepository, webhookEventRepository, refundRepository,
                userRepository, userRoleRepository, bookingService, auditService, new ObjectMapper());
        ReflectionTestUtils.setField(paymentService, "webhookSecret", webhookSecret);
    }

    @Test
    void testQuoteCalculationAndConflictCheck() {
        UUID vehicleId = UUID.randomUUID();
        Vehicle vehicle = activeVehicle(vehicleId, 200000L, 300000L);
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.DAYS);

        when(vehicleRepository.findById(vehicleId)).thenReturn(Optional.of(vehicle));
        when(bookingRepository.findConflictingBookings(eq(vehicleId), any(), any())).thenReturn(List.of());
        when(blackoutRepository.findOverlapping(eq(vehicleId), any(), any())).thenReturn(List.of());
        when(quoteRepository.save(any(Quote.class))).thenAnswer(inv -> {
            Quote q = inv.getArgument(0);
            q.setId(UUID.randomUUID());
            return q;
        });

        QuoteRequest req = new QuoteRequest();
        req.setVehicleId(vehicleId);
        req.setStartAt(start);
        req.setEndAt(end);

        var quote = quoteService.createQuote(req);
        // 2 days * 200000 = 400000 subtotal; 10% fee = 40000; 18% GST on 440000 = 79200; deposit = 300000
        assertEquals(400000L, quote.getSubtotalPaise());
        assertEquals(40000L, quote.getFeesPaise());
        assertEquals(79200L, quote.getTaxPaise());
        assertEquals(300000L, quote.getDepositPaise());
        assertEquals(819200L, quote.getTotalPaise());

        // Unavailable slot throws 409 Conflict
        when(bookingRepository.findConflictingBookings(eq(vehicleId), any(), any())).thenReturn(List.of(new Booking()));
        ApiException conflict = assertThrows(ApiException.class, () -> quoteService.createQuote(req));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatus());
    }

    @Test
    void testBookingIdempotencyAndOverlapConflict() {
        UUID customerId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID quoteId = UUID.randomUUID();
        User customer = activeUser(customerId, "cust@rentigo.com");
        Vehicle vehicle = activeVehicle(vehicleId, 150000L, 200000L);

        Quote quote = new Quote();
        quote.setId(quoteId);
        quote.setVehicle(vehicle);
        quote.setStartsAt(Instant.now().plus(2, ChronoUnit.DAYS));
        quote.setEndsAt(Instant.now().plus(3, ChronoUnit.DAYS));
        quote.setSubtotalPaise(150000L);
        quote.setFeesPaise(15000L);
        quote.setTaxPaise(29700L);
        quote.setDepositPaise(200000L);
        quote.setTotalPaise(394700L);
        quote.setExpiresAt(Instant.now().plusSeconds(600));

        CreateBookingRequest req = new CreateBookingRequest();
        req.setQuoteId(quoteId);
        req.setIdempotencyKey("idem-1");

        when(userRepository.findByEmail("cust@rentigo.com")).thenReturn(Optional.of(customer));
        when(bookingRepository.findByCustomerIdAndIdempotencyKey(customerId, "idem-1")).thenReturn(Optional.empty());
        when(quoteRepository.findById(quoteId)).thenReturn(Optional.of(quote));
        when(vehicleRepository.findByIdForUpdate(vehicleId)).thenReturn(Optional.of(vehicle));
        when(bookingRepository.findConflictingBookings(eq(vehicleId), any(), any())).thenReturn(List.of());
        when(blackoutRepository.findOverlapping(eq(vehicleId), any(), any())).thenReturn(List.of());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(UUID.randomUUID());
            return b;
        });

        var created = bookingService.createBooking("cust@rentigo.com", req);
        assertEquals("PENDING_PAYMENT", created.getStatus());
        assertEquals(394700L, created.getTotalPaise());

        // Overlapping conflict throws 409
        req.setIdempotencyKey("idem-2");
        when(bookingRepository.findByCustomerIdAndIdempotencyKey(customerId, "idem-2")).thenReturn(Optional.empty());
        when(bookingRepository.findConflictingBookings(eq(vehicleId), any(), any())).thenReturn(List.of(new Booking()));
        ApiException conflict = assertThrows(ApiException.class, () -> bookingService.createBooking("cust@rentigo.com", req));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatus());
    }

    @Test
    void testBookingStateMachineAndCancelPolicy() {
        UUID customerId = UUID.randomUUID();
        User customer = activeUser(customerId, "cust@rentigo.com");
        Vehicle vehicle = activeVehicle(UUID.randomUUID(), 200000L, 300000L);

        Booking booking = new Booking();
        booking.setId(UUID.randomUUID());
        booking.setCustomer(customer);
        booking.setVehicle(vehicle);
        booking.setStartsAt(Instant.now().plus(48, ChronoUnit.HOURS));
        booking.setEndsAt(Instant.now().plus(72, ChronoUnit.HOURS));
        booking.setStatus("CONFIRMED");
        booking.setSubtotalPaise(200000L);
        booking.setTaxPaise(39600L);
        booking.setDepositPaise(300000L);
        booking.setTotalPaise(559600L);

        // Illegal transition throws 409
        assertThrows(ApiException.class, () -> bookingService.transitionStatus(booking, "COMPLETED"));

        // Cancel >= 24h before pickup refunds subtotal + tax + deposit
        when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));
        when(userRepository.findByEmail("cust@rentigo.com")).thenReturn(Optional.of(customer));
        when(userRoleRepository.findRolesByUserId(customerId)).thenReturn(Set.of(Role.CUSTOMER));

        var result = bookingService.cancelBooking(booking.getId(), "cust@rentigo.com");
        assertEquals("CANCELLED", result.get("status"));
        assertEquals(539600L, result.get("estimatedRefundPaise"));
    }

    @Test
    void testWebhookSignatureAndIdempotency() throws Exception {
        UUID bookingId = UUID.randomUUID();
        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setStatus("PENDING_PAYMENT");

        Payment payment = new Payment();
        payment.setId(UUID.randomUUID());
        payment.setBooking(booking);
        payment.setProviderOrderId("order_rzp_123");
        payment.setAmountPaise(500000L);
        payment.setStatus("CREATED");

        String payload = "{\"event\":\"payment.captured\",\"event_id\":\"evt_1\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_1\",\"order_id\":\"order_rzp_123\"}}}}";
        String validSig = hmacSha256(payload, webhookSecret);

        // Bad signature rejected with 401
        ApiException invalidSig = assertThrows(ApiException.class,
                () -> paymentService.verifyAndProcessWebhook(payload, "deadbeef", "evt_1"));
        assertEquals(HttpStatus.UNAUTHORIZED, invalidSig.getStatus());

        // Valid signature transitions payment & booking
        when(webhookEventRepository.existsByProviderEventId("evt_1")).thenReturn(false);
        when(paymentRepository.findByProviderOrderId("order_rzp_123")).thenReturn(Optional.of(payment));
        assertTrue(paymentService.verifyAndProcessWebhook(payload, validSig, "evt_1"));
        assertEquals("CAPTURED", payment.getStatus());
        assertEquals("CONFIRMED", booking.getStatus());

        // Replay is idempotent
        when(webhookEventRepository.existsByProviderEventId("evt_1")).thenReturn(true);
        assertFalse(paymentService.verifyAndProcessWebhook(payload, validSig, "evt_1"));
    }

    private User activeUser(UUID id, String email) {
        User u = new User();
        u.setId(id);
        u.setFullName("Test User");
        u.setEmail(email);
        u.setStatus(User.UserStatus.ACTIVE);
        return u;
    }

    private Vehicle activeVehicle(UUID id, long pricePerDay, long deposit) {
        Vehicle v = new Vehicle();
        v.setId(id);
        v.setOwner(activeUser(UUID.randomUUID(), "owner@rentigo.com"));
        v.setMake("Hyundai");
        v.setModel("Creta");
        v.setVehicleType("SUV");
        v.setTransmission("Automatic");
        v.setFuelType("Petrol");
        v.setSeats(5);
        v.setCity("Mumbai");
        v.setPickupAddress("Bandra West");
        v.setPricePerDayPaise(pricePerDay);
        v.setSecurityDepositPaise(deposit);
        v.setListingStatus(Vehicle.ListingStatus.ACTIVE);
        return v;
    }

    private String hmacSha256(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
