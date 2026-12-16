package com.ducvm.backend.repository;

import com.ducvm.backend.entity.Payment;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Page<Payment> findByInvoice_Id(UUID invoiceId, Pageable pageable);

    List<Payment> findByInvoice_IdOrderByCreatedAtDesc(UUID invoiceId);

    List<Payment> findByInvoice_IdAndStatusIn(UUID invoiceId, Collection<String> statuses);

    Optional<Payment> findByProviderTransactionId(String providerTransactionId);

    Optional<Payment> findByStripeCheckoutSessionId(String sessionId);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    @Query("select coalesce(sum(payment.amount), 0) from Payment payment "
        + "where payment.invoice.id = :invoiceId and payment.status = :status")
    BigDecimal sumAmountByInvoiceAndStatus(
        @Param("invoiceId") UUID invoiceId,
        @Param("status") String status
    );

    List<Payment> findByStatusAndPaidAtBetween(
        String status,
        OffsetDateTime from,
        OffsetDateTime to
    );

    @Query(
        value = """
            select payment from Payment payment
            where exists (
                  select apartmentResident.id from ApartmentResident apartmentResident
                  where apartmentResident.apartment = payment.invoice.apartment
                    and apartmentResident.resident.user.id = :residentUserId
              )
            order by payment.createdAt desc
            """,
        countQuery = """
            select count(payment) from Payment payment
            where exists (
                  select apartmentResident.id from ApartmentResident apartmentResident
                  where apartmentResident.apartment = payment.invoice.apartment
                    and apartmentResident.resident.user.id = :residentUserId
              )
            """
    )
    Page<Payment> findResidentHistory(
        @Param("residentUserId") UUID residentUserId,
        Pageable pageable
    );

    boolean existsByProofAttachment_Id(UUID attachmentId);

    long countByInvoice_Apartment_Building_Manager_IdAndStatus(UUID managerId, String status);

}
