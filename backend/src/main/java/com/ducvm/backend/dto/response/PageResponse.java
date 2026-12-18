package com.ducvm.backend.dto.response;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;

public record PageResponse<T>(
    @NotNull List<@NotNull @Valid T> items,
    @Min(0) int page,
    @Min(1) @Max(100) int size,
    @Min(0) long totalElements,
    @Min(0) int totalPages
) {
    public static <T> PageResponse<T> from(Page<T> result) {
        return new PageResponse<>(
            result.getContent(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages()
        );
    }
}
