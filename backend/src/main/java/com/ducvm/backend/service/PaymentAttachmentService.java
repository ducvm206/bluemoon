package com.ducvm.backend.service;

import com.ducvm.backend.entity.PaymentAttachment;
import com.ducvm.backend.dto.response.PaymentResponses;
import com.ducvm.backend.dto.response.OperationResponse;
import java.util.Optional;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

public interface PaymentAttachmentService {
    PaymentResponses.Attachment storeProof(MultipartFile file, UUID uploadedBy);

    Optional<PaymentResponses.Attachment> findProof(UUID attachmentId);

    Optional<PaymentResponses.ProofContent> readProof(UUID attachmentId);

    OperationResponse deleteUnusedProof(UUID attachmentId);
}
