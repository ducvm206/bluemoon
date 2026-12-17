package com.ducvm.backend.dto.response;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.UUID;

public record BuildingResponse(
    @NotNull UUID id,
    @NotBlank @Size(max = 120) String name,
    @NotBlank String address,
    String description,
    UUID managerId,
    String managerName,
    @NotNull OffsetDateTime createdAt,
    @NotNull OffsetDateTime updatedAt
) {}
