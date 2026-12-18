package com.ducvm.backend.service;

import com.ducvm.backend.entity.Invoice;
import com.ducvm.backend.dto.response.InvoiceResponses;
import com.ducvm.backend.dto.request.InvoiceRequests;
import com.ducvm.backend.enums.InvoiceStatus;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InvoiceService {
    InvoiceResponses.Invoice generateInvoice(UUID apartmentId, LocalDate billingPeriod, UUID createdBy);

    InvoiceResponses.GenerationResult generateInvoicesForBuilding(UUID buildingId, LocalDate billingPeriod, UUID createdBy);

    Optional<InvoiceResponses.Invoice> findInvoice(UUID invoiceId);

    Optional<InvoiceResponses.Invoice> findInvoiceForUser(UUID invoiceId, UUID userId);

    Page<InvoiceResponses.Invoice> findInvoices(
        InvoiceRequests.Search search,
        UUID managerUserId,
        UUID residentUserId,
        Pageable pageable
    );

    InvoiceResponses.Invoice issueInvoice(UUID invoiceId);

    InvoiceResponses.Invoice adjustInvoice(UUID invoiceId, InvoiceRequests.Adjustment changes, UUID adjustedBy);
}
