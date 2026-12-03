package com.rentigo.api.controller;

import com.rentigo.api.entity.Refund;
import com.rentigo.api.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/intent")
    public ResponseEntity<Map<String, Object>> createPaymentIntent(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody PaymentIntentRequest request) {
        return ResponseEntity.ok(paymentService.createPaymentIntent(request.bookingId(), userDetails.getUsername()));
    }

    @PostMapping("/webhooks/razorpay")
    public ResponseEntity<Map<String, Object>> razorpayWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) {
        boolean processed = paymentService.verifyAndProcessWebhook(payload, signature, eventId);
        return ResponseEntity.ok(Map.of("received", true, "newlyProcessed", processed));
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<Map<String, Object>> getPayment(@AuthenticationPrincipal UserDetails userDetails,
                                                          @PathVariable UUID paymentId) {
        return ResponseEntity.ok(paymentService.getPayment(paymentId, userDetails.getUsername()));
    }

    @PostMapping("/{paymentId}/refund")
    public ResponseEntity<Map<String, Object>> createRefund(@AuthenticationPrincipal UserDetails userDetails,
                                                            @PathVariable UUID paymentId,
                                                            @RequestBody(required = false) RefundRequest request) {
        Long amountPaise = request != null ? request.amountPaise() : null;
        Refund refund = paymentService.createRefund(paymentId, amountPaise, userDetails.getUsername());
        return ResponseEntity.ok(Map.of(
                "refundId", refund.getId(),
                "amountPaise", refund.getAmountPaise(),
                "status", refund.getStatus()
        ));
    }

    public record PaymentIntentRequest(@NotNull UUID bookingId) {}
    public record RefundRequest(Long amountPaise) {}
}
