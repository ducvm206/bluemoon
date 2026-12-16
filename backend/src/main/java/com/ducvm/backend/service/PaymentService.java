package com.ducvm.backend.service;

import com.ducvm.backend.entity.Payment;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PaymentService {
    String createStripeCheckoutSession(UUID invoiceId, UUID residentUserId, BigDecimal amount);

    Payment submitManualPayment(UUID invoiceId, UUID residentUserId, BigDecimal amount, UUID proofAttachmentId);

    Payment approveManualPayment(UUID paymentId, UUID managerUserId);

    Payment rejectManualPayment(UUID paymentId, UUID managerUserId, String reason);

    Optional<Payment> findPayment(UUID paymentId);

    Page<Payment> findPaymentHistory(UUID residentUserId, Pageable pageable);

    void processStripeWebhook(String signature, String rawPayload);
}
