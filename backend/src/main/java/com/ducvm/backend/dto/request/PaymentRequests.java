package com.ducvm.backend.dto.request;

import com.ducvm.backend.enums.PaymentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

public final class PaymentRequests {
    private PaymentRequests() {}

    public record CreateCheckoutSession(
        @NotNull UUID invoiceId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount
    ) {}

    /** Upload proof separately as multipart/form-data, then reference its ID here. */
    public record SubmitManualPayment(
        @NotNull UUID invoiceId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        @NotNull UUID proofAttachmentId,
        String notes
    ) {}

    public record ApproveManualPayment(String notes) {}

    public record RejectManualPayment(@NotBlank String reason) {}

    public record Search(
        UUID invoiceId,
        PaymentStatus status,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {}

    /** Bind as multipart/form-data using @RequestPart, not @RequestBody. */
    public record UploadProof(@NotNull MultipartFile file) {}

    /**
     * Internal request value only. The controller must bind a raw String with @RequestBody and
     * read the Stripe-Signature header separately before creating this value.
     */
    public record StripeWebhook(String signature, String rawPayload) {}
}
