package com.ducvm.backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import com.ducvm.backend.util.Utils;

public final class UtilityReadingRequests {
    private UtilityReadingRequests() {}

    /** Standard reading input; lower corrections must use the approved adjustment workflow. */
    public record Upsert(
        @NotNull UUID apartmentId,
        @NotNull UUID feeCategoryId,
        @NotNull LocalDate billingPeriod,
        @NotNull @DecimalMin("0.000") BigDecimal previousReading,
        @NotNull @DecimalMin("0.000") BigDecimal currentReading,
        String notes
    ) {
        @AssertTrue(message = "currentReading must be greater than or equal to previousReading")
        public boolean isReadingRangeValid() {
            return previousReading == null
                || currentReading == null
                || currentReading.compareTo(previousReading) >= 0;
        }

        @AssertTrue(message = "billingPeriod must be the first day of a month")
        public boolean isBillingPeriodMonthStart() {
            return Utils.isFirstDayOfMonth(billingPeriod);
        }
    }

    public record Search(UUID apartmentId, UUID feeCategoryId, LocalDate billingPeriod) {
        @AssertTrue(message = "billingPeriod must be the first day of a month")
        public boolean isBillingPeriodMonthStart() {
            return Utils.isFirstDayOfMonth(billingPeriod);
        }
    }
}
