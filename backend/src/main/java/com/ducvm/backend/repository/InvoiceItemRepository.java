package com.ducvm.backend.repository;

import com.ducvm.backend.entity.InvoiceItem;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, UUID> {
    List<InvoiceItem> findByInvoice_IdOrderByCreatedAtAsc(UUID invoiceId);
}
