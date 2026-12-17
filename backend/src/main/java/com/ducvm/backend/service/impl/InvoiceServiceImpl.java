package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.InvoiceResponses;
import com.ducvm.backend.dto.request.InvoiceRequests;
import com.ducvm.backend.entity.AuditLog;
import com.ducvm.backend.entity.Invoice;
import com.ducvm.backend.entity.InvoiceItem;
import com.ducvm.backend.enums.FeeCalculationMethod;
import com.ducvm.backend.enums.InvoiceStatus;
import com.ducvm.backend.enums.PaymentStatus;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.ApartmentRepository;
import com.ducvm.backend.repository.ApartmentResidentRepository;
import com.ducvm.backend.repository.FeeCategoryRepository;
import com.ducvm.backend.repository.FeeRateRepository;
import com.ducvm.backend.repository.InvoiceItemRepository;
import com.ducvm.backend.repository.InvoiceRepository;
import com.ducvm.backend.repository.PaymentRepository;
import com.ducvm.backend.repository.UserRepository;
import com.ducvm.backend.repository.UtilityReadingRepository;
import com.ducvm.backend.service.AuditLogService;
import com.ducvm.backend.service.InvoiceService;
import com.ducvm.backend.util.Utils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class InvoiceServiceImpl implements InvoiceService {
    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final ApartmentRepository apartmentRepository;
    private final FeeCategoryRepository feeCategoryRepository;
    private final FeeRateRepository feeRateRepository;
    private final UtilityReadingRepository utilityReadingRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;
    private final AuditLogService auditLogService;

    @Override
    public InvoiceResponses.Invoice generateInvoice(UUID apartmentId, LocalDate billingPeriod, UUID createdBy) {
        validatePeriod(billingPeriod);
        var apartment = apartmentRepository.findById(apartmentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment was not found"));
        if (invoiceRepository.existsByApartment_IdAndBillingPeriod(apartmentId, billingPeriod)) {
            throw new ApiException(HttpStatus.CONFLICT, "An invoice already exists for this apartment and period");
        }

        Invoice invoice = new Invoice();
        invoice.setApartment(apartment);
        invoice.setBillingPeriod(billingPeriod);
        invoice.setIssueDate(LocalDate.now());
        invoice.setDueDate(invoice.getIssueDate().plusDays(15));
        invoice.setStatus(InvoiceStatus.DRAFT.getValue());
        if (createdBy != null) {
            invoice.setCreatedBy(userRepository.findById(createdBy)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Creator account was not found")));
        }
        invoice = invoiceRepository.save(invoice);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (var category : feeCategoryRepository.findByActiveTrue()) {
            FeeCalculationMethod method = FeeCalculationMethod.valueOf(category.getCalculationMethod());
            if (method == FeeCalculationMethod.MANUAL) {
                continue;
            }
            var rate = feeRateRepository.findEffectiveRate(category.getId(), billingPeriod)
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                    "No effective rate is configured for fee category " + category.getName()));

            BigDecimal quantity = BigDecimal.ONE;
            com.ducvm.backend.entity.UtilityReading reading = null;
            if (method == FeeCalculationMethod.PER_UNIT) {
                reading = utilityReadingRepository.findByApartment_IdAndBillingPeriod(apartmentId, billingPeriod)
                    .stream().filter(candidate -> candidate.getFeeCategory().getId().equals(category.getId()))
                    .findFirst().orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                        "A utility reading is required for fee category " + category.getName()));
                quantity = reading.getConsumption();
            } else if (category.getUnit() != null
                && (category.getUnit().equalsIgnoreCase("m2") || category.getUnit().equalsIgnoreCase("m²"))) {
                quantity = apartment.getAreaSqm();
            }
            if (quantity == null) {
                throw new ApiException(HttpStatus.CONFLICT, "Apartment area is required for " + category.getName());
            }

            InvoiceItem item = new InvoiceItem();
            item.setInvoice(invoice);
            item.setFeeCategory(category);
            item.setDescription(category.getName());
            item.setQuantity(quantity);
            item.setUnitPrice(rate.getUnitPrice());
            item.setAmount(quantity.multiply(rate.getUnitPrice()).setScale(2, RoundingMode.HALF_UP));
            item.setUtilityReading(reading);
            invoiceItemRepository.save(item);
            subtotal = subtotal.add(item.getAmount());
        }

        invoice.setSubtotal(subtotal);
        invoice.setDiscountAmount(BigDecimal.ZERO);
        invoice.setTotalAmount(subtotal);
        invoiceRepository.save(invoice);
        return response(invoice);
    }

    @Override
    public InvoiceResponses.GenerationResult generateInvoicesForBuilding(
        UUID buildingId,
        LocalDate billingPeriod,
        UUID createdBy
    ) {
        validatePeriod(billingPeriod);
        var apartments = apartmentRepository.findByBuilding_Id(buildingId);
        var generated = new ArrayList<InvoiceResponses.Invoice>();
        for (var apartment : apartments) {
            if (!invoiceRepository.existsByApartment_IdAndBillingPeriod(apartment.getId(), billingPeriod)) {
                generated.add(generateInvoice(apartment.getId(), billingPeriod, createdBy));
            }
        }
        return new InvoiceResponses.GenerationResult(generated.size(), generated);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InvoiceResponses.Invoice> findInvoice(UUID invoiceId) {
        return invoiceRepository.findById(invoiceId).map(this::response);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InvoiceResponses.Invoice> findInvoiceForUser(UUID invoiceId, UUID userId) {
        return invoiceRepository.findById(invoiceId).map(invoice -> {
            boolean managerOwns = invoice.getApartment().getBuilding().getManager() != null
                && invoice.getApartment().getBuilding().getManager().getId().equals(userId);
            boolean residentOwns = apartmentResidentRepository.existsByApartment_IdAndResident_User_IdAndEndDateIsNull(
                invoice.getApartment().getId(), userId);
            if (!managerOwns && !residentOwns) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Invoice is outside the account's access scope");
            }
            return response(invoice);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceResponses.Invoice> findInvoices(
        InvoiceRequests.Search search,
        UUID managerUserId,
        UUID residentUserId,
        Pageable pageable
    ) {
        return invoiceRepository.searchInvoicesForActor(
            search.apartmentId(), search.buildingId(), search.status() == null ? null : search.status().getValue(),
            search.fromPeriod(), search.toPeriod(), managerUserId, residentUserId, pageable
        ).map(this::response);
    }

    @Override
    public InvoiceResponses.Invoice issueInvoice(UUID invoiceId) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        if (!InvoiceStatus.DRAFT.getValue().equals(invoice.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Only draft invoices can be issued");
        }
        invoice.setStatus(InvoiceStatus.ISSUED.getValue());
        invoice.setIssuedAt(OffsetDateTime.now());
        return response(invoiceRepository.save(invoice));
    }

    @Override
    public InvoiceResponses.Invoice adjustInvoice(UUID invoiceId, InvoiceRequests.Adjustment changes, UUID adjustedBy) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        if (!InvoiceStatus.DRAFT.getValue().equals(invoice.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Only draft invoices may be adjusted");
        }
        if (changes.subtotal().signum() < 0 || changes.discountAmount().signum() < 0
            || changes.discountAmount().compareTo(changes.subtotal()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invoice amounts are invalid");
        }
        Map<String, Object> oldValues = Map.of(
            "subtotal", invoice.getSubtotal(), "discountAmount", invoice.getDiscountAmount(), "notes", safe(invoice.getNotes()));
        invoice.setSubtotal(changes.subtotal());
        invoice.setDiscountAmount(changes.discountAmount());
        invoice.setTotalAmount(changes.subtotal().subtract(changes.discountAmount()));
        invoice.setNotes(changes.notes());
        Invoice saved = invoiceRepository.save(invoice);

        AuditLog log = new AuditLog();
        if (adjustedBy != null) {
            log.setUser(userRepository.findById(adjustedBy)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Adjusting user was not found")));
        }
        log.setAction("ADJUST");
        log.setEntityType("INVOICE");
        log.setEntityId(invoiceId.toString());
        log.setOldValues(oldValues);
        log.setNewValues(Map.of("subtotal", saved.getSubtotal(), "discountAmount", saved.getDiscountAmount(),
            "totalAmount", saved.getTotalAmount(), "notes", safe(saved.getNotes()), "reason", changes.reason()));
        auditLogService.record(log);
        return response(saved);
    }

    private InvoiceResponses.Invoice response(Invoice invoice) {
        BigDecimal paid = paymentRepository.sumAmountByInvoiceAndStatus(invoice.getId(), PaymentStatus.SUCCEEDED.getValue());
        return ServiceResponseMapper.toResponse(invoice,
            invoiceItemRepository.findByInvoice_IdOrderByCreatedAtAsc(invoice.getId()), paid == null ? BigDecimal.ZERO : paid);
    }

    private static void validatePeriod(LocalDate period) {
        if (period == null || !Utils.isFirstDayOfMonth(period)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Billing period must be the first day of a month");
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
