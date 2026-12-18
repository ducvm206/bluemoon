package com.ducvm.backend.dto.request;

import com.ducvm.backend.enums.MaintenancePriority;
import com.ducvm.backend.enums.MaintenanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.util.UUID;

public final class MaintenanceRequests {
    private MaintenanceRequests() {}

    public record Create(
        @NotNull UUID apartmentId,
        @NotBlank @Size(max = 200) String title,
        @NotBlank String description,
        @Size(max = 50) String category,
        @NotNull MaintenancePriority priority
    ) {}

    public record Update(
        @NotNull MaintenanceStatus status,
        UUID assignedTo,
        String resolutionNotes
    ) {}

    public record Search(
        UUID apartmentId,
        UUID buildingId,
        MaintenanceStatus status,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {}
}
