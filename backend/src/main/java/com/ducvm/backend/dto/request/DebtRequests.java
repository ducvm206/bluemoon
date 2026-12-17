package com.ducvm.backend.dto.request;

import com.ducvm.backend.enums.InvoiceStatus;
import java.util.UUID;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public final class DebtRequests {
    private DebtRequests() {}

    public record Search(
        UUID buildingId,
        UUID apartmentId,
        InvoiceStatus status,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {}
}
