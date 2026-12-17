package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.DebtRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.DebtResponses;
import com.ducvm.backend.dto.response.InvoiceResponses;
import com.ducvm.backend.dto.response.PageResponse;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.service.DebtService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/debts")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@RequiredArgsConstructor
public class DebtController {
    private final DebtService debtService;
    private final ControllerSupport support;

    @GetMapping
    public ApiResponse<PageResponse<InvoiceResponses.Invoice>> list(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute DebtRequests.Search search
    ) {
        UUID managerId = managerId(jwt, search.buildingId(), search.apartmentId());
        var results = debtService.findOutstandingInvoices(search.buildingId(), search.apartmentId(), managerId).stream()
            .filter(invoice -> search.status() == null || invoice.status() == search.status()).toList();
        var page = support.pageable(search.page(), search.size());
        int start = Math.min(Math.toIntExact(page.getOffset()), results.size());
        int end = Math.min(start + page.getPageSize(), results.size());
        int pages = results.isEmpty() ? 0 : (int) Math.ceil((double) results.size() / page.getPageSize());
        return ApiResponse.of(200, new PageResponse<>(results.subList(start, end), search.page(),
            search.size(), results.size(), pages));
    }

    @GetMapping("/summary")
    public ApiResponse<DebtResponses.Summary> summary(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) UUID buildingId,
        @RequestParam(required = false) UUID apartmentId
    ) {
        return ApiResponse.of(200, debtService.getSummary(buildingId, apartmentId, managerId(jwt, buildingId, apartmentId)));
    }

    private UUID managerId(Jwt jwt, UUID buildingId, UUID apartmentId) {
        var actor = support.currentUser(jwt);
        if (!RoleName.MANAGER.getValue().equals(actor.getRole().getName())) return null;
        if (buildingId != null) support.requireBuildingAccess(buildingId, jwt);
        if (apartmentId != null) support.requireApartmentAccess(apartmentId, jwt);
        return actor.getId();
    }
}
