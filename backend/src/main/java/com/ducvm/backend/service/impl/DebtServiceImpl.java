package com.ducvm.backend.service.impl;

import com.ducvm.backend.util.Constant;

import com.ducvm.backend.dto.response.DebtResponses;
import com.ducvm.backend.dto.response.InvoiceResponses;
import com.ducvm.backend.enums.PaymentStatus;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.InvoiceItemRepository;
import com.ducvm.backend.repository.InvoiceRepository;
import com.ducvm.backend.repository.PaymentRepository;
import com.ducvm.backend.service.DebtService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DebtServiceImpl implements DebtService {
    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final PaymentRepository paymentRepository;

    @Override
    public DebtResponses.InvoiceBalance calculateOutstandingBalance(UUID invoiceId) {
        var invoice = invoiceRepository.findById(invoiceId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        return ServiceResponseMapper.toBalance(invoice, paidAmount(invoiceId));
    }

    @Override
    public List<InvoiceResponses.Invoice> findOutstandingInvoices(UUID buildingId, UUID apartmentId) {
        return invoiceRepository.findOutstandingInvoices(apartmentId, buildingId).stream()
            .map(invoice -> ServiceResponseMapper.toResponse(
                invoice,
                invoiceItemRepository.findByInvoice_IdOrderByCreatedAtAsc(invoice.getId()),
                paidAmount(invoice.getId())
            )).toList();
    }

    @Override
    public List<InvoiceResponses.Invoice> findOutstandingInvoices(UUID buildingId, UUID apartmentId, UUID managerUserId) {
        return invoiceRepository.findOutstandingInvoicesForActor(apartmentId, buildingId, managerUserId).stream()
            .map(invoice -> ServiceResponseMapper.toResponse(invoice,
                invoiceItemRepository.findByInvoice_IdOrderByCreatedAtAsc(invoice.getId()), paidAmount(invoice.getId())))
            .toList();
    }

    @Override
    public DebtResponses.Summary getSummary(UUID buildingId, UUID apartmentId, UUID managerUserId) {
        var outstanding = findOutstandingInvoices(buildingId, apartmentId, managerUserId);
        BigDecimal total = outstanding.stream().map(InvoiceResponses.Invoice::remainingAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DebtResponses.Summary(outstanding.size(), total, Constant.CURRENCY_VND);
    }

    private BigDecimal paidAmount(UUID invoiceId) {
        BigDecimal amount = paymentRepository.sumAmountByInvoiceAndStatus(
            invoiceId, PaymentStatus.SUCCEEDED.getValue());
        return amount == null ? BigDecimal.ZERO : amount;
    }
}
