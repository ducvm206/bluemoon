package com.ducvm.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;
import java.time.LocalDate;
import java.util.UUID;

public final class ReportRequests {
    private ReportRequests() {}

    public record DateRange(
        @NotNull LocalDate from,
        @NotNull LocalDate to,
        UUID buildingId
    ) {
        @AssertTrue(message = "to must be on or after from")
        public boolean isDateRangeValid() {
            return from == null || to == null || !to.isBefore(from);
        }
    }

    public record DebtAsOf(@NotNull LocalDate asOfDate, UUID buildingId) {}
}
