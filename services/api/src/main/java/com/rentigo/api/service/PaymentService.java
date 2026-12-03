package com.rentigo.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rentigo.api.common.ApiException;
import com.rentigo.api.entity.Booking;
import com.rentigo.api.entity.Payment;
import com.rentigo.api.entity.PaymentWebhookEvent;
import com.rentigo.api.entity.Refund;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.UserRole.Role;
import com.rentigo.api.repository.BookingRepository;
import com.rentigo.api.repository.PaymentRepository;
import com.rentigo.api.repository.PaymentWebhookEventRepository;
import com.rentigo.api.repository.RefundRepository;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.UserRoleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final PaymentWebhookEventRepository webhookEventRepository;
    private final RefundRepository refundRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final BookingService bookingService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    @Value("${app.razorpay.webhook-secret:dev_webhook_secret}")
    private String webhookSecret;

    public PaymentService(PaymentRepository paymentRepository,
                          BookingRepository bookingRepository,
                          PaymentWebhookEventRepository webhookEventRepository,
                          RefundRepository refundRepository,
                          UserRepository userRepository,
                          UserRoleRepository userRoleRepository,
                          BookingService bookingService,
                          AuditService auditService,
                          ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.webhookEventRepository = webhookEventRepository;
        this.refundRepository = refundRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.bookingService = bookingService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> createPaymentIntent(UUID bookingId, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getCustomer().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized to pay for this booking");
        }
        if (!"PENDING_PAYMENT".equals(booking.getStatus()) && !"DRAFT".equals(booking.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE", "Booking is not awaiting payment");
        }

        String orderId = "order_rzp_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setProvider("RAZORPAY_SANDBOX");
        payment.setProviderOrderId(orderId);
        payment.setAmountPaise(booking.getTotalPaise());
        payment.setStatus("CREATED");
        payment = paymentRepository.save(payment);

        return Map.of(
                "paymentId", payment.getId(),
                "bookingId", booking.getId(),
                "provider", payment.getProvider(),
                "providerOrderId", orderId,
                "amountPaise", payment.getAmountPaise(),
                "currency", booking.getCurrency(),
                "status", payment.getStatus()
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPayment(UUID paymentId, String requesterEmail) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Payment not found"));
        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        boolean isCustomer = payment.getBooking().getCustomer().getId().equals(requester.getId());
        boolean isAdmin = userRoleRepository.findRolesByUserId(requester.getId()).contains(Role.ADMIN);
        if (!isCustomer && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized to view this payment");
        }
        return Map.of(
                "paymentId", payment.getId(),
                "bookingId", payment.getBooking().getId(),
                "provider", payment.getProvider(),
                "providerOrderId", payment.getProviderOrderId() != null ? payment.getProviderOrderId() : "",
                "providerPaymentId", payment.getProviderPaymentId() != null ? payment.getProviderPaymentId() : "",
                "amountPaise", payment.getAmountPaise(),
                "status", payment.getStatus(),
                "createdAt", payment.getCreatedAt()
        );
    }

    @Transactional
    public boolean verifyAndProcessWebhook(String rawPayload, String signature, String headerEventId) {
        if (!verifyHmacSignature(rawPayload, signature)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_SIGNATURE", "Webhook signature verification failed");
        }

        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            String eventType = root.path("event").asText("payment.captured");
            String eventId = (headerEventId != null && !headerEventId.isBlank())
                    ? headerEventId
                    : root.path("event_id").asText("");
            if (eventId.isBlank()) {
                eventId = sha256Hex(rawPayload);
            }

            if (webhookEventRepository.existsByProviderEventId(eventId)) {
                return false; // Already processed idempotently
            }

            PaymentWebhookEvent event = new PaymentWebhookEvent();
            event.setProviderEventId(eventId);
            event.setEventType(eventType);

            JsonNode entity = root.path("payload").path("payment").path("entity");
            String orderId = entity.path("order_id").asText(null);
            String providerPaymentId = entity.path("id").asText(null);

            if (orderId != null && !orderId.isBlank()) {
                paymentRepository.findByProviderOrderId(orderId).ifPresent(payment -> {
                    if ("payment.captured".equals(eventType)) {
                        payment.setStatus("CAPTURED");
                        if (providerPaymentId != null && !providerPaymentId.isBlank()) {
                            payment.setProviderPaymentId(providerPaymentId);
                        }
                        paymentRepository.save(payment);
                        Booking booking = payment.getBooking();
                        if ("PENDING_PAYMENT".equals(booking.getStatus()) || "DRAFT".equals(booking.getStatus())) {
                            bookingService.transitionStatus(booking, "CONFIRMED");
                            bookingRepository.save(booking);
                        }
                    } else if ("payment.failed".equals(eventType)) {
                        payment.setStatus("FAILED");
                        paymentRepository.save(payment);
                        Booking booking = payment.getBooking();
                        if ("PENDING_PAYMENT".equals(booking.getStatus())) {
                            bookingService.transitionStatus(booking, "PAYMENT_FAILED");
                            bookingRepository.save(booking);
                        }
                    }
                });
            }

            event.setProcessingStatus(PaymentWebhookEvent.ProcessingStatus.PROCESSED);
            event.setProcessedAt(Instant.now());
            webhookEventRepository.save(event);
            return true;
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_PAYLOAD", "Malformed webhook payload");
        }
    }

    @Transactional
    public Refund createRefund(UUID paymentId, Long amountPaise, String adminEmail) {
        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Admin not found"));
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Payment not found"));
        long refundAmount = amountPaise != null ? amountPaise : payment.getAmountPaise();
        if (refundAmount <= 0 || refundAmount > payment.getAmountPaise()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REFUND_AMOUNT", "Refund amount must be within captured payment amount");
        }

        Refund refund = new Refund();
        refund.setPayment(payment);
        refund.setProviderRefundId("rfnd_rzp_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        refund.setAmountPaise(refundAmount);
        refund.setStatus("PROCESSED");
        refund = refundRepository.save(refund);

        auditService.logAction(admin.getId(), "REFUND_CREATED", "REFUND", refund.getId(),
                "{\"paymentId\":\"" + paymentId + "\",\"amountPaise\":" + refundAmount + "}");
        return refund;
    }

    public boolean verifyHmacSignature(String payload, String signature) {
        if (payload == null || signature == null || signature.isBlank()) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)))
                    .getBytes(StandardCharsets.UTF_8);
            byte[] actual = signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(expected, actual);
        } catch (Exception e) {
            return false;
        }
    }

    private String sha256Hex(String input) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
