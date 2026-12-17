package com.ducvm.backend.service;

import com.ducvm.backend.entity.Payment;
import com.ducvm.backend.dto.response.PaymentResponses;
import com.ducvm.backend.dto.response.StripeWebhookResponse;
import com.ducvm.backend.enums.PaymentStatus;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PaymentService {
    PaymentResponses.CheckoutSession createStripeCheckoutSession(UUID invoiceId, UUID residentUserId, BigDecimal amount);

    PaymentResponses.Payment submitManualPayment(UUID invoiceId, UUID residentUserId, BigDecimal amount, UUID proofAttachmentId);

    PaymentResponses.Payment approveManualPayment(UUID paymentId, UUID managerUserId);

    PaymentResponses.Payment rejectManualPayment(UUID paymentId, UUID managerUserId, String reason);

    Optional<PaymentResponses.Payment> findPayment(UUID paymentId);

    Optional<PaymentResponses.Payment> findPaymentByProof(UUID attachmentId);

    Page<PaymentResponses.Payment> findPaymentHistory(UUID residentUserId, Pageable pageable);

    Page<PaymentResponses.Payment> findPayments(UUID invoiceId, PaymentStatus status, UUID managerUserId, Pageable pageable);

    StripeWebhookResponse processStripeWebhook(String signature, String rawPayload);
}
