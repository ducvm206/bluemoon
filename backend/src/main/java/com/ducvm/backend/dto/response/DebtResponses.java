package com.ducvm.backend.dto.response;

import com.ducvm.backend.util.Constant;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ducvm.backend.enums.InvoiceStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.AssertTrue;
import java.math.BigDecimal;
import java.util.UUID;

public final class DebtResponses {
    private DebtResponses() {}

    public record InvoiceBalance(
        @NotNull UUID invoiceId,
        @NotNull UUID apartmentId,
        @NotBlank String apartmentNumber,
        @NotNull @DecimalMin("0.00") BigDecimal invoiceAmount,
        @NotNull @DecimalMin("0.00") BigDecimal paidAmount,
        @NotNull @DecimalMin("0.00") BigDecimal remainingAmount,
        @NotBlank @Pattern(regexp = Constant.CURRENCY_VND) String currency,
        @NotNull InvoiceStatus status
    ) {
        @AssertTrue(message = "remainingAmount must equal invoiceAmount minus paidAmount")
        @JsonIgnore
        public boolean isBalanceValid() {
            return invoiceAmount == null || paidAmount == null || remainingAmount == null
                || remainingAmount.compareTo(invoiceAmount.subtract(paidAmount)) == 0;
        }
    }

    public record Summary(
        long outstandingInvoiceCount,
        @NotNull @DecimalMin("0.00") BigDecimal totalOutstanding,
        @NotBlank @Pattern(regexp = Constant.CURRENCY_VND) String currency
    ) {}
}
