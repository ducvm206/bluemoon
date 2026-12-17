package com.ducvm.backend.dto.response;

import com.ducvm.backend.util.Constant;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ducvm.backend.enums.InvoiceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class InvoiceResponses {
    private InvoiceResponses() {}

    public record Invoice(
        @NotNull UUID id,
        @NotNull UUID apartmentId,
        @NotBlank String apartmentNumber,
        @NotNull UUID buildingId,
        @NotNull LocalDate billingPeriod,
        @NotNull LocalDate issueDate,
        @NotNull LocalDate dueDate,
        @NotNull @DecimalMin("0.00") BigDecimal subtotal,
        @NotNull @DecimalMin("0.00") BigDecimal discountAmount,
        @NotNull @DecimalMin("0.00") BigDecimal totalAmount,
        @NotNull @DecimalMin("0.00") BigDecimal paidAmount,
        @NotNull @DecimalMin("0.00") BigDecimal remainingAmount,
        @NotBlank @Pattern(regexp = Constant.CURRENCY_VND) String currency,
        @NotNull InvoiceStatus status,
        String notes,
        @NotNull List<@NotNull @Valid Item> items,
        OffsetDateTime issuedAt,
        @NotNull OffsetDateTime createdAt,
        @NotNull OffsetDateTime updatedAt
    ) {
        @AssertTrue(message = "dueDate must not be before issueDate")
        @JsonIgnore
        public boolean isDueDateValid() {
            return issueDate == null || dueDate == null || !dueDate.isBefore(issueDate);
        }

        @AssertTrue(message = "billingPeriod must be the first day of a month")
        @JsonIgnore
        public boolean isBillingPeriodMonthStart() {
            return billingPeriod == null || billingPeriod.getDayOfMonth() == 1;
        }

        @AssertTrue(message = "remainingAmount must equal totalAmount minus paidAmount")
        @JsonIgnore
        public boolean isBalanceValid() {
            return totalAmount == null || paidAmount == null || remainingAmount == null
                || remainingAmount.compareTo(totalAmount.subtract(paidAmount)) == 0;
        }

        @AssertTrue(message = "totalAmount must equal subtotal minus discountAmount")
        @JsonIgnore
        public boolean isTotalValid() {
            return subtotal == null || discountAmount == null || totalAmount == null
                || totalAmount.compareTo(subtotal.subtract(discountAmount)) == 0;
        }
    }

    public record Item(
        @NotNull UUID id,
        UUID feeCategoryId,
        @NotBlank String description,
        @NotNull @DecimalMin("0.000") BigDecimal quantity,
        @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
        @NotNull @DecimalMin("0.00") BigDecimal amount,
        UUID utilityReadingId
    ) {}

    public record GenerationResult(
        @jakarta.validation.constraints.Min(0) int generatedCount,
        @NotNull List<@NotNull @Valid Invoice> invoices
    ) {}
}
