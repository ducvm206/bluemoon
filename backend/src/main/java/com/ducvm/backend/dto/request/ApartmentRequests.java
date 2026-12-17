package com.ducvm.backend.dto.request;

import com.ducvm.backend.enums.ApartmentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.math.BigDecimal;
import java.util.UUID;

public final class ApartmentRequests {
    private ApartmentRequests() {}

    public record Upsert(
        @NotNull UUID buildingId,
        @NotBlank @Size(max = 30) String apartmentNumber,
        Integer floorNumber,
        @DecimalMin(value = "0.01") BigDecimal areaSqm,
        @NotNull ApartmentStatus status,
        String description
    ) {}

    public record Search(
        UUID buildingId,
        ApartmentStatus status,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {}
}
