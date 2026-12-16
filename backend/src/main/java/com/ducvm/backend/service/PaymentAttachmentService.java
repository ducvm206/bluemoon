package com.ducvm.backend.service;

import com.ducvm.backend.entity.PaymentAttachment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

public interface PaymentAttachmentService {
    PaymentAttachment storeProof(MultipartFile file, UUID uploadedBy);

    Optional<PaymentAttachment> findProof(UUID attachmentId);

    void deleteUnusedProof(UUID attachmentId);
}
