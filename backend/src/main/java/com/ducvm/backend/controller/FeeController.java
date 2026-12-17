package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.FeeRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.FeeResponses;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.service.FeeManagementService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@RequiredArgsConstructor
public class FeeController {
    private final FeeManagementService feeManagementService;
    private final RequestEntityMapper mapper;

    @PostMapping("/fee-categories")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<FeeResponses.Category> createCategory(
        @Valid @RequestBody FeeRequests.CategoryUpsert request
    ) {
        return ApiResponse.of(201, feeManagementService.createFeeCategory(mapper.toFeeCategory(request)));
    }

    @GetMapping("/fee-categories")
    public ApiResponse<List<FeeResponses.Category>> listCategories(
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return ApiResponse.of(200, feeManagementService.findFeeCategories(activeOnly));
    }

    @GetMapping("/fee-categories/{id}")
    public ApiResponse<FeeResponses.Category> getCategory(@PathVariable UUID id) {
        return ApiResponse.of(200, feeManagementService.findFeeCategory(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Fee category was not found")));
    }

    @PutMapping("/fee-categories/{id}")
    public ApiResponse<FeeResponses.Category> updateCategory(
        @PathVariable UUID id,
        @Valid @RequestBody FeeRequests.CategoryUpsert request
    ) {
        var changes = mapper.toFeeCategory(request);
        if (request.active() == null) {
            var current = feeManagementService.findFeeCategory(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Fee category was not found"));
            changes.setActive(current.active());
        }
        return ApiResponse.of(200, feeManagementService.updateFeeCategory(id, changes));
    }

    @DeleteMapping("/fee-categories/{id}")
    public ApiResponse<FeeResponses.Category> deactivateCategory(@PathVariable UUID id) {
        return ApiResponse.of(200, feeManagementService.deactivateFeeCategory(id));
    }

    @PostMapping("/fee-categories/{id}/rates")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<FeeResponses.Rate> addRate(
        @PathVariable UUID id,
        @Valid @RequestBody FeeRequests.RateCreate request
    ) {
        return ApiResponse.of(201, feeManagementService.addFeeRate(id, mapper.toFeeRate(request)));
    }

    @GetMapping("/fee-rates")
    public ApiResponse<List<FeeResponses.Rate>> listRates(
        @RequestParam UUID feeCategoryId,
        @RequestParam(required = false) LocalDate effectiveOn,
        @RequestParam(defaultValue = "false") boolean currentOnly
    ) {
        if (currentOnly || effectiveOn != null) {
            LocalDate date = effectiveOn == null ? LocalDate.now() : effectiveOn;
            return ApiResponse.of(200, feeManagementService.findEffectiveFeeRate(feeCategoryId, date).stream().toList());
        }
        return ApiResponse.of(200, feeManagementService.findFeeRates(feeCategoryId));
    }
}
