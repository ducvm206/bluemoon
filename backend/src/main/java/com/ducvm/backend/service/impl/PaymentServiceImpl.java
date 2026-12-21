package com.ducvm.backend.service.impl;

import com.ducvm.backend.util.Constant;

import com.ducvm.backend.dto.response.PaymentResponses;
import com.ducvm.backend.dto.response.StripeWebhookResponse;
import com.ducvm.backend.entity.Payment;
import com.ducvm.backend.entity.StripeWebhookEvent;
import com.ducvm.backend.enums.InvoiceStatus;
import com.ducvm.backend.enums.PaymentMethod;
import com.ducvm.backend.enums.PaymentStatus;
import com.ducvm.backend.enums.StripeEventStatus;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.ApartmentResidentRepository;
import com.ducvm.backend.repository.InvoiceRepository;
import com.ducvm.backend.repository.PaymentAttachmentRepository;
import com.ducvm.backend.repository.PaymentRepository;
import com.ducvm.backend.repository.StripeWebhookEventRepository;
import com.ducvm.backend.repository.UserRepository;
import com.ducvm.backend.service.PaymentService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl implements PaymentService {
    private static final List<String> RESERVED_STATUSES = List.of(
        PaymentStatus.PENDING.getValue(), PaymentStatus.AWAITING_APPROVAL.getValue(), PaymentStatus.SUCCEEDED.getValue());

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;
    private final PaymentAttachmentRepository attachmentRepository;
    private final StripeWebhookEventRepository stripeWebhookEventRepository;
    private final StripeGateway stripeGateway;

    @Override
    public PaymentResponses.CheckoutSession createStripeCheckoutSession(
        UUID invoiceId,
        UUID residentUserId,
        BigDecimal amount
    ) {
        if (amount != null && amount.stripTrailingZeros().scale() > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Stripe requires a whole number of VND");
        }
        var invoice = invoiceRepository.findByIdForUpdate(invoiceId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        requireResidentOwnsInvoice(invoiceId, residentUserId);
        validatePaymentAmount(invoice.getStatus(), amount);
        ensureAmountAvailable(invoiceId, invoice.getTotalAmount(), amount, null);

        Payment payment = new Payment();
        payment.setInvoice(invoice);
        payment.setAmount(amount.setScale(2, RoundingMode.UNNECESSARY));
        payment.setCurrency(Constant.CURRENCY_VND);
        payment.setMethod(PaymentMethod.STRIPE.getValue());
        payment.setStatus(PaymentStatus.PENDING.getValue());
        payment = paymentRepository.saveAndFlush(payment);

        var checkout = stripeGateway.createCheckout(payment.getId().toString(),
            amount.setScale(0, RoundingMode.UNNECESSARY).longValueExact(),
            "Apartment invoice " + invoice.getId());
        payment.setStripeCheckoutSessionId(checkout.sessionId());
        payment.setProvider("STRIPE");
        paymentRepository.save(payment);
        return new PaymentResponses.CheckoutSession(payment.getId(), checkout.checkoutUrl(), checkout.expiresAt());
    }

    @Override
    public PaymentResponses.Payment submitManualPayment(
        UUID invoiceId,
        UUID residentUserId,
        BigDecimal amount,
        UUID proofAttachmentId
    ) {
        var invoice = invoiceRepository.findByIdForUpdate(invoiceId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        requireResidentOwnsInvoice(invoiceId, residentUserId);
        validatePaymentAmount(invoice.getStatus(), amount);
        ensureAmountAvailable(invoiceId, invoice.getTotalAmount(), amount, null);
        var proof = attachmentRepository.findById(proofAttachmentId)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Payment proof was not found"));
        if (!proof.getUploadedBy().getId().equals(residentUserId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Payment proof must be uploaded by the resident");
        }
        if (paymentRepository.existsByProofAttachment_Id(proofAttachmentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Payment proof is already attached to a payment");
        }

        Payment payment = new Payment();
        payment.setInvoice(invoice);
        payment.setAmount(amount.setScale(2, RoundingMode.UNNECESSARY));
        payment.setCurrency(Constant.CURRENCY_VND);
        payment.setMethod(PaymentMethod.MANUAL.getValue());
        payment.setStatus(PaymentStatus.AWAITING_APPROVAL.getValue());
        payment.setProofAttachment(proof);
        return ServiceResponseMapper.toResponse(paymentRepository.save(payment));
    }

    @Override
    public PaymentResponses.Payment approveManualPayment(UUID paymentId, UUID managerUserId) {
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment was not found"));
        requireManagerOwnsPayment(payment, managerUserId);
        if (!PaymentMethod.MANUAL.getValue().equals(payment.getMethod())
            || !PaymentStatus.AWAITING_APPROVAL.getValue().equals(payment.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Payment is not awaiting manual approval");
        }
        var invoice = invoiceRepository.findByIdForUpdate(payment.getInvoice().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        ensureAmountAvailable(invoice.getId(), invoice.getTotalAmount(), payment.getAmount(), payment.getId());
        payment.setStatus(PaymentStatus.SUCCEEDED.getValue());
        payment.setPaidAt(OffsetDateTime.now());
        payment.setConfirmedBy(userRepository.findById(managerUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Manager account was not found")));
        Payment saved = paymentRepository.save(payment);
        updateInvoiceStatus(invoice);
        return ServiceResponseMapper.toResponse(saved);
    }

    @Override
    public PaymentResponses.Payment rejectManualPayment(UUID paymentId, UUID managerUserId, String reason) {
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment was not found"));
        requireManagerOwnsPayment(payment, managerUserId);
        if (!PaymentMethod.MANUAL.getValue().equals(payment.getMethod())
            || !PaymentStatus.AWAITING_APPROVAL.getValue().equals(payment.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Payment is not awaiting manual approval");
        }
        payment.setStatus(PaymentStatus.REJECTED.getValue());
        payment.setNotes(reason);
        payment.setConfirmedBy(userRepository.findById(managerUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Manager account was not found")));
        payment.setPaidAt(null);
        return ServiceResponseMapper.toResponse(paymentRepository.save(payment));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentResponses.Payment> findPayment(UUID paymentId) {
        return paymentRepository.findById(paymentId).map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentResponses.Payment> findPaymentByProof(UUID attachmentId) {
        return paymentRepository.findByProofAttachment_Id(attachmentId).map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PaymentResponses.Payment> findPaymentHistory(UUID residentUserId, Pageable pageable) {
        return paymentRepository.findResidentHistory(residentUserId, pageable)
            .map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PaymentResponses.Payment> findPayments(
        UUID invoiceId,
        PaymentStatus status,
        UUID managerUserId,
        Pageable pageable
    ) {
        return paymentRepository.searchPayments(invoiceId, status == null ? null : status.getValue(), managerUserId, pageable)
            .map(ServiceResponseMapper::toResponse);
    }

    @Override
    public StripeWebhookResponse processStripeWebhook(String signature, String rawPayload) {
        StripeGateway.Event event = stripeGateway.verifyAndReadEvent(signature, rawPayload);
        if (event.id() == null || event.id().isBlank() || stripeWebhookEventRepository.existsByStripeEventId(event.id())) {
            return new StripeWebhookResponse(true);
        }
        StripeWebhookEvent storedEvent = new StripeWebhookEvent();
        storedEvent.setStripeEventId(event.id());
        storedEvent.setEventType(event.type());
        storedEvent.setPayload(Map.of("sessionId", event.sessionId(), "amount", event.amountVnd(), "currency", event.currency()));
        storedEvent.setProcessingStatus(StripeEventStatus.PENDING.getValue());
        stripeWebhookEventRepository.saveAndFlush(storedEvent);

        if (event.type().equals("checkout.session.completed")
            || event.type().equals("checkout.session.async_payment_succeeded")) {
            settleStripePayment(event);
        } else if (event.type().equals("checkout.session.expired")
            || event.type().equals("checkout.session.async_payment_failed")) {
            markStripePaymentFailed(event);
        }
        storedEvent.setProcessingStatus(StripeEventStatus.PROCESSED.getValue());
        storedEvent.setProcessedAt(OffsetDateTime.now());
        stripeWebhookEventRepository.save(storedEvent);
        return new StripeWebhookResponse(true);
    }

    private void settleStripePayment(StripeGateway.Event event) {
        Payment payment = paymentRepository.findByStripeCheckoutSessionId(event.sessionId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stripe session is not associated with a payment"));
        if (!"paid".equals(event.paymentStatus()) || !"vnd".equalsIgnoreCase(event.currency())
            || payment.getAmount().compareTo(BigDecimal.valueOf(event.amountVnd())) != 0) {
            payment.setStatus(PaymentStatus.FAILED.getValue());
            paymentRepository.save(payment);
            return;
        }
        if (PaymentStatus.SUCCEEDED.getValue().equals(payment.getStatus())) return;
        var invoice = invoiceRepository.findByIdForUpdate(payment.getInvoice().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        ensureAmountAvailable(invoice.getId(), invoice.getTotalAmount(), payment.getAmount(), payment.getId());
        payment.setStatus(PaymentStatus.SUCCEEDED.getValue());
        payment.setPaidAt(OffsetDateTime.now());
        payment.setStripePaymentIntentId(event.paymentIntentId());
        paymentRepository.save(payment);
        updateInvoiceStatus(invoice);
    }

    private void markStripePaymentFailed(StripeGateway.Event event) {
        paymentRepository.findByStripeCheckoutSessionId(event.sessionId()).ifPresent(payment -> {
            if (!PaymentStatus.SUCCEEDED.getValue().equals(payment.getStatus())) {
                payment.setStatus(PaymentStatus.FAILED.getValue());
                paymentRepository.save(payment);
            }
        });
    }

    private void updateInvoiceStatus(com.ducvm.backend.entity.Invoice invoice) {
        BigDecimal paid = paymentRepository.sumAmountByInvoiceAndStatus(
            invoice.getId(), PaymentStatus.SUCCEEDED.getValue());
        if (paid.compareTo(invoice.getTotalAmount()) >= 0) {
            invoice.setStatus(InvoiceStatus.PAID.getValue());
        } else if (paid.signum() > 0) {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID.getValue());
        } else if (invoice.getDueDate().isBefore(java.time.LocalDate.now())) {
            invoice.setStatus(InvoiceStatus.OVERDUE.getValue());
        }
        invoiceRepository.save(invoice);
    }

    private void requireResidentOwnsInvoice(UUID invoiceId, UUID residentUserId) {
        var invoice = invoiceRepository.findById(invoiceId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        if (!apartmentResidentRepository.existsByApartment_IdAndResident_User_IdAndEndDateIsNull(
            invoice.getApartment().getId(), residentUserId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Invoice does not belong to the resident's household");
        }
    }

    private void requireManagerOwnsPayment(Payment payment, UUID managerUserId) {
        var building = payment.getInvoice().getApartment().getBuilding();
        if (building.getManager() == null || !building.getManager().getId().equals(managerUserId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Payment is outside the manager's assigned buildings");
        }
    }

    private void validatePaymentAmount(String invoiceStatus, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment amount must be positive with at most two decimals");
        }
        if (InvoiceStatus.DRAFT.getValue().equals(invoiceStatus)
            || InvoiceStatus.CANCELLED.getValue().equals(invoiceStatus)
            || InvoiceStatus.PAID.getValue().equals(invoiceStatus)) {
            throw new ApiException(HttpStatus.CONFLICT, "Invoice is not payable");
        }
    }

    private void ensureAmountAvailable(UUID invoiceId, BigDecimal total, BigDecimal amount, UUID excludedPaymentId) {
        BigDecimal reserved = paymentRepository.sumReservedAmount(invoiceId, RESERVED_STATUSES, excludedPaymentId);
        if (amount.compareTo(total.subtract(reserved)) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Payment exceeds the invoice's remaining balance");
        }
    }
}
