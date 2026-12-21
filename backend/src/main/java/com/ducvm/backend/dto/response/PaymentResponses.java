package com.ducvm.backend.dto.response;

import com.ducvm.backend.util.Constant;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ducvm.backend.enums.PaymentMethod;
import com.ducvm.backend.enums.PaymentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class PaymentResponses {
    private PaymentResponses() {}

    public record Payment(
        @NotNull UUID id,
        @NotNull UUID invoiceId,
        String apartmentNumber,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank @Pattern(regexp = Constant.CURRENCY_VND) String currency,
        @NotNull PaymentMethod method,
        @NotNull PaymentStatus status,
        @Valid Attachment proof,
        String providerTransactionId,
        OffsetDateTime paidAt,
        UUID confirmedBy,
        @NotNull OffsetDateTime createdAt
    ) {
        @AssertTrue(message = "manual payments must include proof")
        @JsonIgnore
        public boolean isManualPaymentProofPresent() {
            return method != PaymentMethod.MANUAL || proof != null;
        }
    }

    public record CheckoutSession(
        @NotNull UUID paymentId,
        @NotBlank String checkoutUrl,
        @NotNull OffsetDateTime expiresAt
    ) {}

    public record Attachment(
        @NotNull UUID id,
        @NotBlank @Size(max = 255) String fileName,
        @NotBlank @Size(max = 150) String mimeType,
        @Positive long sizeBytes,
        @NotNull UUID uploadedBy,
        @NotNull OffsetDateTime uploadedAt
    ) {}

    public record ProofContent(
        @NotBlank @Size(max = 255) String fileName,
        @NotBlank @Size(max = 150) String mimeType,
        @NotNull byte[] content
    ) {}
}
