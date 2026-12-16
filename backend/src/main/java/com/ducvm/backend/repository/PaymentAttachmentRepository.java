package com.ducvm.backend.repository;

import com.ducvm.backend.entity.PaymentAttachment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentAttachmentRepository extends JpaRepository<PaymentAttachment, UUID> {
    Optional<PaymentAttachment> findByStorageKey(String storageKey);

    boolean existsByIdAndUploadedBy_Id(UUID id, UUID uploadedById);
}
