package com.ducvm.backend.dto.response;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Common response envelope: {@code code} mirrors the HTTP status code. */
public record ApiResponse<T>(
    @Min(100) @Max(599) int code,
    @NotNull @Valid T data
) {
    public static <T> ApiResponse<T> of(int code, T data) {
        return new ApiResponse<>(code, data);
    }
}
