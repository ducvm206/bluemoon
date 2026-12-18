package com.ducvm.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import com.ducvm.backend.util.Utils;

public record UtilityReadingResponse(
    @NotNull UUID id,
    @NotNull UUID apartmentId,
    @NotNull UUID feeCategoryId,
    @NotNull LocalDate billingPeriod,
    @NotNull @DecimalMin("0.000") BigDecimal previousReading,
    @NotNull @DecimalMin("0.000") BigDecimal currentReading,
    @NotNull @DecimalMin("0.000") BigDecimal consumption,
    UUID recordedBy,
    @NotNull OffsetDateTime recordedAt,
    String notes
) {
    @AssertTrue(message = "currentReading must be greater than or equal to previousReading")
    @JsonIgnore
    public boolean isReadingRangeValid() {
        return previousReading == null
            || currentReading == null
            || currentReading.compareTo(previousReading) >= 0;
    }

    @AssertTrue(message = "billingPeriod must be the first day of a month")
    @JsonIgnore
    public boolean isBillingPeriodMonthStart() {
        return Utils.isFirstDayOfMonth(billingPeriod);
    }
}
