package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.PaymentResponses;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.entity.PaymentAttachment;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.PaymentAttachmentRepository;
import com.ducvm.backend.repository.PaymentRepository;
import com.ducvm.backend.repository.UserRepository;
import com.ducvm.backend.service.PaymentAttachmentService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentAttachmentServiceImpl implements PaymentAttachmentService {
    private static final long MAX_FILE_BYTES = 10 * 1024 * 1024;

    private final PaymentAttachmentRepository attachmentRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

    @Value("${app.payment-proof.storage-directory:./uploads/payment-proofs}")
    private String storageDirectory;

    @Override
    public PaymentResponses.Attachment storeProof(MultipartFile file, UUID uploadedBy) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment proof file is required");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Payment proof must not exceed 10 MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !java.util.Set.of(
            "application/pdf", "image/jpeg", "image/png", "image/webp").contains(contentType.toLowerCase(java.util.Locale.ROOT))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment proof must be a PDF or a supported image");
        }
        var user = userRepository.findById(uploadedBy)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Uploader account was not found"));

        String storageKey = UUID.randomUUID().toString();
        Path directory = Path.of(storageDirectory).toAbsolutePath().normalize();
        Path destination = directory.resolve(storageKey).normalize();
        if (!destination.startsWith(directory)) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store payment proof");
        }
        try {
            Files.createDirectories(directory);
            try (var inputStream = file.getInputStream()) {
                Files.copy(inputStream, destination);
            }
            PaymentAttachment attachment = new PaymentAttachment();
            attachment.setStorageKey(storageKey);
            attachment.setFileName(safeFileName(file.getOriginalFilename()));
            attachment.setMimeType(contentType);
            attachment.setSizeBytes(file.getSize());
            attachment.setUploadedBy(user);
            return toResponse(attachmentRepository.save(attachment));
        } catch (IOException | RuntimeException exception) {
            try {
                Files.deleteIfExists(destination);
            } catch (IOException ignored) {
                // Keep the original storage failure as the actionable error.
            }
            if (exception instanceof ApiException apiException) {
                throw apiException;
            }
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store payment proof");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentResponses.Attachment> findProof(UUID attachmentId) {
        return attachmentRepository.findById(attachmentId).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentResponses.ProofContent> readProof(UUID attachmentId) {
        return attachmentRepository.findById(attachmentId).map(attachment -> {
            Path directory = Path.of(storageDirectory).toAbsolutePath().normalize();
            Path path = directory.resolve(attachment.getStorageKey()).normalize();
            if (!path.startsWith(directory)) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Payment proof storage path is invalid");
            }
            try {
                return new PaymentResponses.ProofContent(
                    attachment.getFileName(), attachment.getMimeType(), Files.readAllBytes(path));
            } catch (IOException exception) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Payment proof file is unavailable");
            }
        });
    }

    @Override
    public OperationResponse deleteUnusedProof(UUID attachmentId) {
        PaymentAttachment attachment = attachmentRepository.findById(attachmentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment proof was not found"));
        if (paymentRepository.existsByProofAttachment_Id(attachmentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Payment proof is already associated with a payment");
        }
        Path directory = Path.of(storageDirectory).toAbsolutePath().normalize();
        Path path = directory.resolve(attachment.getStorageKey()).normalize();
        try {
            if (path.startsWith(directory)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not delete payment proof");
        }
        attachmentRepository.delete(attachment);
        return new OperationResponse(true, "Payment proof deleted successfully");
    }

    private PaymentResponses.Attachment toResponse(PaymentAttachment attachment) {
        return new PaymentResponses.Attachment(
            attachment.getId(), attachment.getFileName(), attachment.getMimeType(), attachment.getSizeBytes(),
            attachment.getUploadedBy().getId(), attachment.getCreatedAt()
        );
    }

    private static String safeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "payment-proof";
        }
        String leafName = Path.of(fileName).getFileName().toString();
        return leafName.replaceAll("[^A-Za-z0-9._ -]", "_");
    }
}
