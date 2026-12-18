package com.ducvm.backend.dto.request;

import com.ducvm.backend.enums.FeeCalculationMethod;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class FeeRequests {
    private FeeRequests() {}

    public record CategoryUpsert(
        @NotBlank @Size(max = 120) String name,
        String description,
        @NotNull FeeCalculationMethod calculationMethod,
        @Size(max = 30) String unit,
        Boolean active
    ) {}

    public record RateCreate(
        @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
        @NotNull LocalDate effectiveFrom,
        LocalDate effectiveTo
    ) {
        @AssertTrue(message = "effectiveTo must be on or after effectiveFrom")
        public boolean isEffectiveDateRangeValid() {
            return effectiveFrom == null
                || effectiveTo == null
                || !effectiveTo.isBefore(effectiveFrom);
        }
    }

    public record RateSearch(LocalDate effectiveOn, boolean currentOnly) {}

    public record CategorySearch(
        boolean activeOnly,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {}
}
