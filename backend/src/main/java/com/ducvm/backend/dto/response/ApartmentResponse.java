package com.ducvm.backend.dto.response;

import com.ducvm.backend.enums.ApartmentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ApartmentResponse(
    @NotNull UUID id,
    @NotNull UUID buildingId,
    String buildingName,
    @NotBlank @Size(max = 30) String apartmentNumber,
    Integer floorNumber,
    @Positive BigDecimal areaSqm,
    @NotNull ApartmentStatus status,
    String description,
    @NotNull OffsetDateTime createdAt,
    @NotNull OffsetDateTime updatedAt
) {}
