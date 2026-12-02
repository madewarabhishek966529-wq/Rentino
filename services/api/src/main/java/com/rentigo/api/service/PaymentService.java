package com.rentigo.api.service;

import com.rentigo.api.entity.Payment;
import com.rentigo.api.entity.PaymentWebhookEvent;
import com.rentigo.api.entity.Refund;
import com.rentigo.api.repository.PaymentRepository;
import com.rentigo.api.repository.PaymentWebhookEventRepository;
import com.rentigo.api.repository.RefundRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentWebhookEventRepository webhookEventRepository;
    private final RefundRepository refundRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          PaymentWebhookEventRepository webhookEventRepository,
                          RefundRepository refundRepository) {
        this.paymentRepository = paymentRepository;
        this.webhookEventRepository = webhookEventRepository;
        this.refundRepository = refundRepository;
    }

    @Transactional
    public Payment createPayment(UUID bookingId, String provider, String providerOrderId, Long amountPaise, String status) {
        Payment payment = new Payment();
        payment.setBooking(null); // Set via service layer with booking lookup
        payment.setProvider(provider);
        payment.setProviderOrderId(providerOrderId);
        payment.setAmountPaise(amountPaise);
        payment.setStatus(status);
        return paymentRepository.save(payment);
    }

    @Transactional
    public boolean processWebhookEvent(String providerEventId, String eventType) {
        // Idempotency: skip if already processed
        if (webhookEventRepository.existsByProviderEventId(providerEventId)) {
            return true; // Already processed
        }

        PaymentWebhookEvent event = new PaymentWebhookEvent();
        event.setProviderEventId(providerEventId);
        event.setEventType(eventType);
        event.setProcessingStatus(PaymentWebhookEvent.ProcessingStatus.PROCESSED);
        event.setProcessedAt(Instant.now());
        webhookEventRepository.save(event);

        return true;
    }

    @Transactional
    public Refund createRefund(UUID paymentId, Long amountPaise) {
        Refund refund = new Refund();
        refund.setPayment(null); // Set via service layer
        refund.setAmountPaise(amountPaise);
        refund.setStatus("PENDING");
        return refundRepository.save(refund);
    }
}