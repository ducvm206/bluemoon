package com.ducvm.backend.dto.response;

import jakarta.validation.constraints.NotBlank;

public record OperationResponse(boolean successful, @NotBlank String message) {}
