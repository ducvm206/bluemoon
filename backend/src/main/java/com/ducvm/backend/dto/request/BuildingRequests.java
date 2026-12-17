package com.ducvm.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.util.UUID;

public final class BuildingRequests {
    private BuildingRequests() {}

    public record Upsert(
        @NotBlank @Size(max = 120) String name,
        @NotBlank String address,
        String description,
        UUID managerId
    ) {}

    public record Search(
        String name,
        UUID managerId,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {}
}
