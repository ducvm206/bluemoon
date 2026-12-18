package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.ReportResponses;
import com.ducvm.backend.enums.PaymentStatus;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.InvoiceRepository;
import com.ducvm.backend.repository.PaymentRepository;
import com.ducvm.backend.service.ReportService;
import com.ducvm.backend.util.Utils;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {
    private static final String CONTENT_TYPE = "text/csv; charset=UTF-8";

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    @Override
    public ReportResponses.CsvExport exportRevenueCsv(LocalDate from, LocalDate to, UUID buildingId) {
        validateRange(from, to);
        var payments = paymentRepository.findByStatusAndPaidAtBetween(
            PaymentStatus.SUCCEEDED.getValue(), from.atStartOfDay().atOffset(ZoneOffset.UTC),
            to.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC).minusNanos(1));
        StringBuilder csv = new StringBuilder("payment_id,invoice_id,building_id,apartment,paid_at,amount,currency\n");
        for (var payment : payments) {
            var invoice = payment.getInvoice();
            if (buildingId != null && !buildingId.equals(invoice.getApartment().getBuilding().getId())) continue;
            csv.append(row(payment.getId(), invoice.getId(), invoice.getApartment().getBuilding().getId(),
                invoice.getApartment().getApartmentNumber(), payment.getPaidAt(), payment.getAmount(), payment.getCurrency()));
        }
        return export("revenue", from, to, csv.toString());
    }

    @Override
    public ReportResponses.CsvExport exportCollectionCsv(LocalDate from, LocalDate to, UUID buildingId) {
        validateRange(from, to);
        var invoices = invoiceRepository.findByIssueDateBetween(from, to);
        StringBuilder csv = new StringBuilder("invoice_id,building_id,apartment,billing_period,total_amount,paid_amount,remaining_amount,status\n");
        for (var invoice : invoices) {
            if (buildingId != null && !buildingId.equals(invoice.getApartment().getBuilding().getId())) continue;
            BigDecimal paid = paymentRepository.sumAmountByInvoiceAndStatus(invoice.getId(), PaymentStatus.SUCCEEDED.getValue());
            if (paid == null) paid = BigDecimal.ZERO;
            csv.append(row(invoice.getId(), invoice.getApartment().getBuilding().getId(),
                invoice.getApartment().getApartmentNumber(), invoice.getBillingPeriod(), invoice.getTotalAmount(),
                paid, invoice.getTotalAmount().subtract(paid), invoice.getStatus()));
        }
        return export("collection", from, to, csv.toString());
    }

    @Override
    public ReportResponses.CsvExport exportDebtCsv(LocalDate asOfDate, UUID buildingId) {
        if (asOfDate == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "As-of date is required");
        }
        var invoices = invoiceRepository.findOutstandingInvoices(null, buildingId);
        StringBuilder csv = new StringBuilder("as_of_date,invoice_id,building_id,apartment,billing_period,total_amount,paid_amount,remaining_amount,due_date,status\n");
        for (var invoice : invoices) {
            if (invoice.getDueDate().isAfter(asOfDate)) continue;
            BigDecimal paid = paymentRepository.sumAmountByInvoiceAndStatus(invoice.getId(), PaymentStatus.SUCCEEDED.getValue());
            if (paid == null) paid = BigDecimal.ZERO;
            csv.append(row(asOfDate, invoice.getId(), invoice.getApartment().getBuilding().getId(),
                invoice.getApartment().getApartmentNumber(), invoice.getBillingPeriod(), invoice.getTotalAmount(),
                paid, invoice.getTotalAmount().subtract(paid), invoice.getDueDate(), invoice.getStatus()));
        }
        return export("debts", asOfDate, asOfDate, csv.toString());
    }

    private static void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Report end date must be on or after its start date");
        }
    }

    private static ReportResponses.CsvExport export(String prefix, LocalDate from, LocalDate to, String content) {
        return new ReportResponses.CsvExport(prefix + "-" + from + "-" + to + ".csv", CONTENT_TYPE, content);
    }

    private static String row(Object... values) {
        return java.util.Arrays.stream(values).map(Utils::csvEscape).collect(java.util.stream.Collectors.joining(","))
            .concat("\n");
    }
}
