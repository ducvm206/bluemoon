package com.ducvm.backend.service;

import com.ducvm.backend.entity.Invoice;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface DebtService {
    BigDecimal calculateOutstandingBalance(UUID invoiceId);

    List<Invoice> findOutstandingInvoices(UUID buildingId, UUID apartmentId);
}
