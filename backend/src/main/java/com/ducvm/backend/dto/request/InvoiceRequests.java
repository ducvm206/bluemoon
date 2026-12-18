package com.ducvm.backend.dto.request;

import com.ducvm.backend.enums.InvoiceStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import com.ducvm.backend.util.Utils;

public final class InvoiceRequests {
    private InvoiceRequests() {}

    public record Generate(
        UUID apartmentId,
        UUID buildingId,
        @NotNull LocalDate billingPeriod
    ) {
        @AssertTrue(message = "Provide exactly one of apartmentId or buildingId")
        public boolean isTargetValid() {
            return (apartmentId == null) != (buildingId == null);
        }

        @AssertTrue(message = "billingPeriod must be the first day of a month")
        public boolean isBillingPeriodMonthStart() {
            return Utils.isFirstDayOfMonth(billingPeriod);
        }
    }

    public record Adjustment(
        @NotNull @DecimalMin("0.00") BigDecimal subtotal,
        @NotNull @DecimalMin("0.00") BigDecimal discountAmount,
        String notes,
        @NotBlank String reason
    ) {
        @AssertTrue(message = "discountAmount cannot exceed subtotal")
        public boolean isDiscountValid() {
            return subtotal == null
                || discountAmount == null
                || discountAmount.compareTo(subtotal) <= 0;
        }
    }

    public record Search(
        UUID apartmentId,
        UUID buildingId,
        InvoiceStatus status,
        LocalDate fromPeriod,
        LocalDate toPeriod,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {
        @AssertTrue(message = "toPeriod must be on or after fromPeriod")
        public boolean isPeriodRangeValid() {
            return fromPeriod == null
                || toPeriod == null
                || !toPeriod.isBefore(fromPeriod);
        }

        @AssertTrue(message = "billing periods must be the first day of a month")
        public boolean arePeriodsMonthStart() {
            return Utils.isFirstDayOfMonth(fromPeriod) && Utils.isFirstDayOfMonth(toPeriod);
        }
    }
}
