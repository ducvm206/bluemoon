package com.ducvm.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ducvm.backend.enums.ResidentRelationship;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class ResidentResponses {
    private ResidentResponses() {}

    public record Resident(
        @NotNull UUID id,
        UUID userId,
        @NotBlank @Size(max = 150) String fullName,
        @Size(max = 30) String phone,
        @Email @Size(max = 255) String email,
        @Size(max = 50) String identityNumber,
        LocalDate dateOfBirth,
        @Size(max = 150) String emergencyContactName,
        @Size(max = 30) String emergencyContactPhone,
        @NotNull List<@NotNull @Valid ApartmentLink> apartments,
        @NotNull OffsetDateTime createdAt,
        @NotNull OffsetDateTime updatedAt
    ) {}

    public record ApartmentLink(
        @NotNull UUID apartmentId,
        String apartmentNumber,
        UUID buildingId,
        @NotNull ResidentRelationship relationship,
        boolean primary,
        @NotNull LocalDate startDate,
        LocalDate endDate
    ) {
        @AssertTrue(message = "endDate must not be before startDate")
        @JsonIgnore
        public boolean isResidencyDateRangeValid() {
            return startDate == null || endDate == null || !endDate.isBefore(startDate);
        }
    }
}
