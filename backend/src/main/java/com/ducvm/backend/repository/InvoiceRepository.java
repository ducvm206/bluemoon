package com.ducvm.backend.repository;

import com.ducvm.backend.entity.Invoice;
import java.time.LocalDate;
import java.util.UUID;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select invoice from Invoice invoice where invoice.id = :invoiceId")
    java.util.Optional<Invoice> findByIdForUpdate(@Param("invoiceId") UUID invoiceId);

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

    @Query("""
        select invoice from Invoice invoice
        where (:apartmentId is null or invoice.apartment.id = :apartmentId)
          and (:buildingId is null or invoice.apartment.building.id = :buildingId)
          and (:status is null or invoice.status = :status)
          and (cast(:fromPeriod as LocalDate) is null or invoice.billingPeriod >= :fromPeriod)
          and (cast(:toPeriod as LocalDate) is null or invoice.billingPeriod <= :toPeriod)
          and (:managerId is null or invoice.apartment.building.manager.id = :managerId)
          and (:residentUserId is null or exists (
              select link.id from ApartmentResident link
              where link.apartment = invoice.apartment and link.resident.user.id = :residentUserId
                and link.endDate is null))
        order by invoice.billingPeriod desc, invoice.id
        """)
    Page<Invoice> searchInvoicesForActor(
        @Param("apartmentId") UUID apartmentId,
        @Param("buildingId") UUID buildingId,
        @Param("status") String status,
        @Param("fromPeriod") LocalDate fromPeriod,
        @Param("toPeriod") LocalDate toPeriod,
        @Param("managerId") UUID managerId,
        @Param("residentUserId") UUID residentUserId,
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

    @Query("""
        select invoice from Invoice invoice
        where (:apartmentId is null or invoice.apartment.id = :apartmentId)
          and (:buildingId is null or invoice.apartment.building.id = :buildingId)
          and (:managerId is null or invoice.apartment.building.manager.id = :managerId)
          and invoice.status in ('ISSUED', 'PARTIALLY_PAID', 'OVERDUE')
          and invoice.totalAmount > coalesce((select sum(payment.amount) from Payment payment
              where payment.invoice = invoice and payment.status = 'SUCCEEDED'), 0)
        order by invoice.dueDate, invoice.id
        """)
    List<Invoice> findOutstandingInvoicesForActor(
        @Param("apartmentId") UUID apartmentId,
        @Param("buildingId") UUID buildingId,
        @Param("managerId") UUID managerId
    );
}
