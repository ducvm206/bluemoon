package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.PaymentRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.dto.response.PageResponse;
import com.ducvm.backend.dto.response.PaymentResponses;
import com.ducvm.backend.dto.response.StripeWebhookResponse;
import com.ducvm.backend.enums.PaymentStatus;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.service.PaymentAttachmentService;
import com.ducvm.backend.service.PaymentService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService paymentService;
    private final PaymentAttachmentService paymentAttachmentService;
    private final ControllerSupport support;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<PageResponse<PaymentResponses.Payment>> list(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute PaymentRequests.Search search
    ) {
        var actor = support.currentUser(jwt);
        UUID managerId = RoleName.MANAGER.getValue().equals(actor.getRole().getName()) ? actor.getId() : null;
        if (search.invoiceId() != null) support.requireInvoiceAccess(search.invoiceId(), jwt);
        var page = support.pageable(search.page(), search.size());
        return ApiResponse.of(200, PageResponse.from(paymentService.findPayments(
            search.invoiceId(), search.status(), managerId, page)));
    }

    @GetMapping("/my-history")
    @PreAuthorize("hasRole('RESIDENT')")
    public ApiResponse<PageResponse<PaymentResponses.Payment>> myHistory(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.of(200, PageResponse.from(paymentService.findPaymentHistory(
            support.currentUserId(jwt), support.pageable(page, size))));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESIDENT')")
    public ApiResponse<PaymentResponses.Payment> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        var payment = paymentService.findPayment(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment was not found"));
        support.requireInvoiceAccess(payment.invoiceId(), jwt);
        return ApiResponse.of(200, payment);
    }

    @PostMapping("/checkout-session")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('RESIDENT')")
    public ApiResponse<PaymentResponses.CheckoutSession> checkout(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody PaymentRequests.CreateCheckoutSession request
    ) {
        return ApiResponse.of(201, paymentService.createStripeCheckoutSession(
            request.invoiceId(), support.currentUserId(jwt), request.amount()));
    }

    @PostMapping("/manual")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('RESIDENT')")
    public ApiResponse<PaymentResponses.Payment> submitManual(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody PaymentRequests.SubmitManualPayment request
    ) {
        return ApiResponse.of(201, paymentService.submitManualPayment(
            request.invoiceId(), support.currentUserId(jwt), request.amount(), request.proofAttachmentId()));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public ApiResponse<PaymentResponses.Payment> approve(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ApiResponse.of(200, paymentService.approveManualPayment(id, support.currentUserId(jwt)));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('MANAGER')")
    public ApiResponse<PaymentResponses.Payment> reject(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody PaymentRequests.RejectManualPayment request
    ) {
        return ApiResponse.of(200, paymentService.rejectManualPayment(id, support.currentUserId(jwt), request.reason()));
    }

    @PostMapping("/proof")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('RESIDENT')")
    public ApiResponse<PaymentResponses.Attachment> uploadProof(
        @AuthenticationPrincipal Jwt jwt,
        @RequestPart("file") MultipartFile file
    ) {
        return ApiResponse.of(201, paymentAttachmentService.storeProof(file, support.currentUserId(jwt)));
    }

    @GetMapping("/proof/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESIDENT')")
    public ApiResponse<PaymentResponses.Attachment> getProof(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id
    ) {
        var proof = paymentAttachmentService.findProof(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment proof was not found"));
        if (RoleName.RESIDENT.getValue().equals(support.currentUser(jwt).getRole().getName())
            && !proof.uploadedBy().equals(support.currentUserId(jwt))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Payment proof belongs to another resident");
        }
        if (RoleName.MANAGER.getValue().equals(support.currentUser(jwt).getRole().getName())) {
            var payment = paymentService.findPaymentByProof(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment proof is not attached to a payment"));
            support.requireInvoiceAccess(payment.invoiceId(), jwt);
        }
        return ApiResponse.of(200, proof);
    }

    @GetMapping("/proof/{id}/content")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESIDENT')")
    public ApiResponse<PaymentResponses.ProofContent> proofContent(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id
    ) {
        var proof = paymentAttachmentService.findProof(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment proof was not found"));
        var actor = support.currentUser(jwt);
        if (RoleName.RESIDENT.getValue().equals(actor.getRole().getName())) {
            if (!proof.uploadedBy().equals(actor.getId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Payment proof belongs to another resident");
            }
        } else if (RoleName.MANAGER.getValue().equals(actor.getRole().getName())) {
            var payment = paymentService.findPaymentByProof(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment proof is not attached to a payment"));
            support.requireInvoiceAccess(payment.invoiceId(), jwt);
        }
        return ApiResponse.of(200, paymentAttachmentService.readProof(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment proof was not found")));
    }

    @DeleteMapping("/proof/{id}")
    @PreAuthorize("hasRole('RESIDENT')")
    public ApiResponse<OperationResponse> deleteProof(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id
    ) {
        var proof = paymentAttachmentService.findProof(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment proof was not found"));
        if (!proof.uploadedBy().equals(support.currentUserId(jwt))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Payment proof belongs to another resident");
        }
        return ApiResponse.of(200, paymentAttachmentService.deleteUnusedProof(id));
    }

    @PostMapping("/stripe/webhook")
    @PreAuthorize("permitAll()")
    public ApiResponse<StripeWebhookResponse> webhook(
        @RequestHeader("Stripe-Signature") String signature,
        @RequestBody String rawPayload
    ) {
        return ApiResponse.of(200, paymentService.processStripeWebhook(signature, rawPayload));
    }
}
