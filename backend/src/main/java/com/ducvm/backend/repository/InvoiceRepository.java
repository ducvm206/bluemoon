package com.ducvm.backend.repository;

import com.ducvm.backend.entity.Invoice;
import java.time.LocalDate;
import java.util.UUID;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    Page<Invoice> findByApartment_Id(UUID apartmentId, Pageable pageable);

    Page<Invoice> findByStatus(String status, Pageable pageable);

    long countByStatus(String status);

    long countByApartment_Building_Manager_IdAndStatus(UUID managerId, String status);

    List<Invoice> findByIssueDateBetween(LocalDate from, LocalDate to);

    List<Invoice> findByApartment_IdAndBillingPeriod(UUID apartmentId, LocalDate billingPeriod);

    boolean existsByApartment_IdAndBillingPeriod(UUID apartmentId, LocalDate billingPeriod);

    @Query("""
        select invoice from Invoice invoice
        where (:apartmentId is null or invoice.apartment.id = :apartmentId)
          and (:buildingId is null or invoice.apartment.building.id = :buildingId)
          and (:status is null or invoice.status = :status)
          and invoice.totalAmount > :minimumTotal
        """)
    Page<Invoice> searchInvoices(
        @Param("apartmentId") UUID apartmentId,
        @Param("buildingId") UUID buildingId,
        @Param("status") String status,
        @Param("minimumTotal") java.math.BigDecimal minimumTotal,
        Pageable pageable
    );

    List<Invoice> findByStatusInAndDueDateBefore(Collection<String> statuses, LocalDate dueDate);

    @Query("""
        select invoice from Invoice invoice
        where (:apartmentId is null or invoice.apartment.id = :apartmentId)
          and (:buildingId is null or invoice.apartment.building.id = :buildingId)
          and invoice.status in ('ISSUED', 'PARTIALLY_PAID', 'OVERDUE')
          and invoice.totalAmount > coalesce(
              (select sum(payment.amount) from Payment payment
               where payment.invoice = invoice and payment.status = 'SUCCEEDED'), 0)
        """)
    List<Invoice> findOutstandingInvoices(
        @Param("apartmentId") UUID apartmentId,
        @Param("buildingId") UUID buildingId
    );
}
