package com.ducvm.backend.dto.response;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.Map;

public record ApiErrorResponse(
    @NotBlank String message,
    @NotNull Map<String, String> details,
    @NotBlank String path,
    @NotNull OffsetDateTime timestamp
) {}
