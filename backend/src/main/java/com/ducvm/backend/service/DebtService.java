package com.ducvm.backend.service;

import com.ducvm.backend.entity.Invoice;
import com.ducvm.backend.dto.response.DebtResponses;
import com.ducvm.backend.dto.response.InvoiceResponses;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface DebtService {
    DebtResponses.InvoiceBalance calculateOutstandingBalance(UUID invoiceId);

    List<InvoiceResponses.Invoice> findOutstandingInvoices(UUID buildingId, UUID apartmentId);

    List<InvoiceResponses.Invoice> findOutstandingInvoices(UUID buildingId, UUID apartmentId, UUID managerUserId);

    DebtResponses.Summary getSummary(UUID buildingId, UUID apartmentId, UUID managerUserId);
}
