package com.ducvm.backend.dto.response;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ReportResponses {
    private ReportResponses() {}

    /** CSV text can be returned directly or wrapped in ApiResponse as needed by the endpoint. */
    public record CsvExport(
        @NotBlank @Size(max = 255) String fileName,
        @NotBlank String contentType,
        @NotNull String content
    ) {}
}
