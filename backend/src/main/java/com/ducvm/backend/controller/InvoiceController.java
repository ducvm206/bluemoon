package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.InvoiceRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.InvoiceResponses;
import com.ducvm.backend.dto.response.PageResponse;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.service.InvoiceService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/invoices")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESIDENT')")
@RequiredArgsConstructor
public class InvoiceController {
    private final InvoiceService invoiceService;
    private final ControllerSupport support;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<InvoiceResponses.Invoice> generateSingle(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody InvoiceRequests.Generate request
    ) {
        if (request.apartmentId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use /generate with buildingId to generate building invoices");
        }
        support.requireApartmentAccess(request.apartmentId(), jwt);
        return ApiResponse.of(201, invoiceService.generateInvoice(
            request.apartmentId(), request.billingPeriod(), support.currentUserId(jwt)));
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<?> generate(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody InvoiceRequests.Generate request
    ) {
        UUID actorId = support.currentUserId(jwt);
        if (request.apartmentId() != null) {
            support.requireApartmentAccess(request.apartmentId(), jwt);
            return ApiResponse.of(201, invoiceService.generateInvoice(request.apartmentId(), request.billingPeriod(), actorId));
        }
        support.requireBuildingAccess(request.buildingId(), jwt);
        return ApiResponse.of(201, invoiceService.generateInvoicesForBuilding(
            request.buildingId(), request.billingPeriod(), actorId));
    }

    @GetMapping
    public ApiResponse<PageResponse<InvoiceResponses.Invoice>> list(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute InvoiceRequests.Search search
    ) {
        var actor = support.currentUser(jwt);
        UUID managerId = null;
        UUID residentId = null;
        if (RoleName.MANAGER.getValue().equals(actor.getRole().getName())) {
            managerId = actor.getId();
            if (search.buildingId() != null) support.requireBuildingAccess(search.buildingId(), jwt);
            if (search.apartmentId() != null) support.requireApartmentAccess(search.apartmentId(), jwt);
        } else if (RoleName.RESIDENT.getValue().equals(actor.getRole().getName())) {
            residentId = actor.getId();
            if (search.apartmentId() != null) support.requireApartmentAccess(search.apartmentId(), jwt);
        }
        var page = support.pageable(search.page(), search.size());
        return ApiResponse.of(200, PageResponse.from(invoiceService.findInvoices(search, managerId, residentId, page)));
    }

    @GetMapping("/{id}")
    public ApiResponse<InvoiceResponses.Invoice> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        var actor = support.currentUser(jwt);
        var invoice = RoleName.ADMIN.getValue().equals(actor.getRole().getName())
            ? invoiceService.findInvoice(id)
            : invoiceService.findInvoiceForUser(id, actor.getId());
        return ApiResponse.of(200, invoice.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found")));
    }

    @PostMapping("/{id}/issue")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<InvoiceResponses.Invoice> issue(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        var invoice = invoiceService.findInvoice(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        support.requireBuildingAccess(invoice.buildingId(), jwt);
        return ApiResponse.of(200, invoiceService.issueInvoice(id));
    }

    @PatchMapping("/{id}/adjust")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<InvoiceResponses.Invoice> adjust(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody InvoiceRequests.Adjustment request
    ) {
        var invoice = invoiceService.findInvoice(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        support.requireBuildingAccess(invoice.buildingId(), jwt);
        return ApiResponse.of(200, invoiceService.adjustInvoice(id, request, support.currentUserId(jwt)));
    }
}
