package com.ducvm.backend.dto.response;

import com.ducvm.backend.enums.MaintenancePriority;
import com.ducvm.backend.enums.MaintenanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MaintenanceResponse(
    @NotNull UUID id,
    @NotNull UUID apartmentId,
    UUID residentId,
    @NotBlank @Size(max = 200) String title,
    @NotBlank String description,
    String category,
    @NotNull MaintenancePriority priority,
    @NotNull MaintenanceStatus status,
    UUID assignedTo,
    String resolutionNotes,
    @NotNull OffsetDateTime submittedAt,
    OffsetDateTime resolvedAt,
    @NotNull OffsetDateTime createdAt,
    @NotNull OffsetDateTime updatedAt
) {}
