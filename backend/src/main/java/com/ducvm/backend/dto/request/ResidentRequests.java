package com.ducvm.backend.dto.request;

import com.ducvm.backend.enums.ResidentRelationship;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.time.LocalDate;
import java.util.UUID;

public final class ResidentRequests {
    private ResidentRequests() {}

    public record Upsert(
        UUID userId,
        @NotBlank @Size(max = 150) String fullName,
        @Size(max = 30) String phone,
        @Email @Size(max = 255) String email,
        @Size(max = 50) String identityNumber,
        LocalDate dateOfBirth,
        @Size(max = 150) String emergencyContactName,
        @Size(max = 30) String emergencyContactPhone
    ) {}

    public record LinkToApartment(
        @NotNull UUID apartmentId,
        @NotNull ResidentRelationship relationship,
        boolean primary,
        @NotNull LocalDate startDate
    ) {}

    public record EndResidency(@NotNull LocalDate endDate) {}

    public record Search(
        UUID apartmentId,
        UUID buildingId,
        String name,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {}
}
