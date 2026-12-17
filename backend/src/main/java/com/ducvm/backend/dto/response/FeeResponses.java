package com.ducvm.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ducvm.backend.enums.FeeCalculationMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.AssertTrue;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class FeeResponses {
    private FeeResponses() {}

    public record Category(
        @NotNull UUID id,
        @NotBlank @Size(max = 120) String name,
        String description,
        @NotNull FeeCalculationMethod calculationMethod,
        String unit,
        boolean active,
        @NotNull OffsetDateTime createdAt,
        @NotNull OffsetDateTime updatedAt
    ) {}

    public record Rate(
        @NotNull UUID id,
        @NotNull UUID feeCategoryId,
        @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
        @NotNull LocalDate effectiveFrom,
        LocalDate effectiveTo,
        OffsetDateTime createdAt
    ) {
        @AssertTrue(message = "effectiveTo must be on or after effectiveFrom")
        @JsonIgnore
        public boolean isEffectiveDateRangeValid() {
            return effectiveFrom == null
                || effectiveTo == null
                || !effectiveTo.isBefore(effectiveFrom);
        }
    }
}
