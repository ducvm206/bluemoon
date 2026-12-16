package com.ducvm.backend.service;

import com.ducvm.backend.entity.Invoice;
import com.ducvm.backend.enums.InvoiceStatus;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InvoiceService {
    Invoice generateInvoice(UUID apartmentId, LocalDate billingPeriod, UUID createdBy);

    int generateInvoicesForBuilding(UUID buildingId, LocalDate billingPeriod, UUID createdBy);

    Optional<Invoice> findInvoice(UUID invoiceId);

    Page<Invoice> findInvoices(UUID apartmentId, InvoiceStatus status, Pageable pageable);

    Invoice issueInvoice(UUID invoiceId);

    Invoice adjustInvoice(UUID invoiceId, Invoice changes, UUID adjustedBy);
}
