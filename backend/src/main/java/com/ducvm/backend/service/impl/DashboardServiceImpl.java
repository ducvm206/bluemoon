package com.ducvm.backend.service.impl;

import com.ducvm.backend.enums.ApartmentStatus;

import com.ducvm.backend.util.Constant;

import com.ducvm.backend.dto.response.DashboardResponses;
import com.ducvm.backend.enums.InvoiceStatus;
import com.ducvm.backend.enums.PaymentStatus;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.ApartmentRepository;
import com.ducvm.backend.repository.ApartmentResidentRepository;
import com.ducvm.backend.repository.InvoiceItemRepository;
import com.ducvm.backend.repository.InvoiceRepository;
import com.ducvm.backend.repository.NotificationRepository;
import com.ducvm.backend.repository.PaymentRepository;
import com.ducvm.backend.repository.ResidentRepository;
import com.ducvm.backend.service.DashboardService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {
    private final ApartmentRepository apartmentRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;
    private final ResidentRepository residentRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationRepository notificationRepository;

    @Override
    public DashboardResponses.Manager getManagerDashboard(UUID managerUserId) {
        LocalDate today = LocalDate.now();
        OffsetDateTime from = today.withDayOfMonth(1).atStartOfDay().atOffset(ZoneOffset.UTC);
        OffsetDateTime to = today.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC).minusNanos(1);
        BigDecimal revenue = paymentRepository.findByStatusAndPaidAtBetween(PaymentStatus.SUCCEEDED.getValue(), from, to)
            .stream().filter(payment -> managerUserId == null
                || (payment.getInvoice().getApartment().getBuilding().getManager() != null
                    && managerUserId.equals(payment.getInvoice().getApartment().getBuilding().getManager().getId())))
            .map(payment -> payment.getAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);

        var outstanding = invoiceRepository.findOutstandingInvoices(null, null).stream()
            .filter(invoice -> managerUserId == null
                || (invoice.getApartment().getBuilding().getManager() != null
                    && managerUserId.equals(invoice.getApartment().getBuilding().getManager().getId())))
            .toList();
        BigDecimal totalOutstanding = BigDecimal.ZERO;
        for (var invoice : outstanding) {
            BigDecimal paid = paymentRepository.sumAmountByInvoiceAndStatus(invoice.getId(), PaymentStatus.SUCCEEDED.getValue());
            totalOutstanding = totalOutstanding.add(invoice.getTotalAmount().subtract(paid == null ? BigDecimal.ZERO : paid));
        }

        BigDecimal invoicedThisMonth = invoiceRepository.findByIssueDateBetween(today.withDayOfMonth(1), today)
            .stream().filter(invoice -> managerUserId == null
                || (invoice.getApartment().getBuilding().getManager() != null
                    && managerUserId.equals(invoice.getApartment().getBuilding().getManager().getId())))
            .map(invoice -> invoice.getTotalAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal collected = invoicedThisMonth.signum() == 0 ? BigDecimal.ZERO
            : revenue.multiply(BigDecimal.valueOf(100)).divide(invoicedThisMonth, 2, RoundingMode.HALF_UP);

        return new DashboardResponses.Manager(
            managerUserId == null ? apartmentRepository.count() : apartmentRepository.countByBuilding_Manager_Id(managerUserId),
            managerUserId == null ? apartmentRepository.countByStatus(ApartmentStatus.OCCUPIED.getValue())
                : apartmentRepository.countByBuilding_Manager_IdAndStatus(managerUserId, ApartmentStatus.OCCUPIED.getValue()),
            managerUserId == null ? residentRepository.count() : residentRepository.countActiveResidentsByManagerId(managerUserId),
            revenue, totalOutstanding, outstanding.size(), collected, Constant.CURRENCY_VND
        );
    }

    @Override
    public DashboardResponses.Resident getResidentDashboard(UUID residentUserId) {
        var resident = residentRepository.findByUser_Id(residentUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resident profile was not found"));
        var links = apartmentResidentRepository.findByResident_IdAndEndDateIsNull(resident.getId());
        var apartments = links.stream().map(link -> ServiceResponseMapper.toResponse(link.getApartment())).toList();
        var currentInvoices = new ArrayList<com.ducvm.backend.dto.response.InvoiceResponses.Invoice>();
        BigDecimal totalDue = BigDecimal.ZERO;
        LocalDate currentPeriod = LocalDate.now().withDayOfMonth(1);
        for (var link : links) {
            invoiceRepository.findByApartment_IdAndBillingPeriod(link.getApartment().getId(), currentPeriod)
                .stream().findFirst().ifPresent(invoice -> currentInvoices.add(mapInvoice(invoice)));
            for (var invoice : invoiceRepository.findOutstandingInvoices(null, link.getApartment().getId())) {
                BigDecimal paid = paymentRepository.sumAmountByInvoiceAndStatus(invoice.getId(), PaymentStatus.SUCCEEDED.getValue());
                totalDue = totalDue.add(invoice.getTotalAmount().subtract(paid == null ? BigDecimal.ZERO : paid));
            }
        }
        return new DashboardResponses.Resident(
            apartments, currentInvoices, totalDue,
            notificationRepository.countByUser_IdAndReadFalse(residentUserId), Constant.CURRENCY_VND
        );
    }

    private com.ducvm.backend.dto.response.InvoiceResponses.Invoice mapInvoice(com.ducvm.backend.entity.Invoice invoice) {
        BigDecimal paid = paymentRepository.sumAmountByInvoiceAndStatus(invoice.getId(), PaymentStatus.SUCCEEDED.getValue());
        return ServiceResponseMapper.toResponse(invoice,
            invoiceItemRepository.findByInvoice_IdOrderByCreatedAtAsc(invoice.getId()), paid == null ? BigDecimal.ZERO : paid);
    }
}
