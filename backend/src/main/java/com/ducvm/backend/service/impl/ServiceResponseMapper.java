package com.ducvm.backend.service.impl;

import com.ducvm.backend.util.Constant;

import com.ducvm.backend.dto.response.ApartmentResponse;
import com.ducvm.backend.dto.response.BuildingResponse;
import com.ducvm.backend.dto.response.FeeResponses;
import com.ducvm.backend.dto.response.UtilityReadingResponse;
import com.ducvm.backend.dto.response.ResidentResponses;
import com.ducvm.backend.dto.response.MaintenanceResponse;
import com.ducvm.backend.dto.response.NotificationResponse;
import com.ducvm.backend.dto.response.AuditLogResponse;
import com.ducvm.backend.dto.response.UserResponse;
import com.ducvm.backend.dto.response.InvoiceResponses;
import com.ducvm.backend.dto.response.DebtResponses;
import com.ducvm.backend.dto.response.PaymentResponses;
import com.ducvm.backend.entity.Apartment;
import com.ducvm.backend.entity.ApartmentResident;
import com.ducvm.backend.entity.Resident;
import com.ducvm.backend.entity.Building;
import com.ducvm.backend.entity.FeeCategory;
import com.ducvm.backend.entity.FeeRate;
import com.ducvm.backend.entity.UtilityReading;
import com.ducvm.backend.entity.MaintenanceRequest;
import com.ducvm.backend.entity.Notification;
import com.ducvm.backend.entity.AuditLog;
import com.ducvm.backend.entity.User;
import com.ducvm.backend.entity.Invoice;
import com.ducvm.backend.entity.InvoiceItem;
import com.ducvm.backend.entity.Payment;
import com.ducvm.backend.enums.ApartmentStatus;
import com.ducvm.backend.enums.FeeCalculationMethod;

final class ServiceResponseMapper {
    private ServiceResponseMapper() {}

    static BuildingResponse toResponse(Building building) {
        return new BuildingResponse(
            building.getId(),
            building.getName(),
            building.getAddress(),
            building.getDescription(),
            building.getManager() == null ? null : building.getManager().getId(),
            building.getManager() == null ? null : building.getManager().getFullName(),
            building.getCreatedAt(),
            building.getUpdatedAt()
        );
    }

    static ApartmentResponse toResponse(Apartment apartment) {
        return new ApartmentResponse(
            apartment.getId(),
            apartment.getBuilding().getId(),
            apartment.getBuilding().getName(),
            apartment.getApartmentNumber(),
            apartment.getFloorNumber(),
            apartment.getAreaSqm(),
            enumValue(ApartmentStatus.class, apartment.getStatus()),
            apartment.getDescription(),
            apartment.getCreatedAt(),
            apartment.getUpdatedAt()
        );
    }

    static FeeResponses.Category toResponse(FeeCategory category) {
        return new FeeResponses.Category(
            category.getId(),
            category.getName(),
            category.getDescription(),
            enumValue(FeeCalculationMethod.class, category.getCalculationMethod()),
            category.getUnit(),
            category.isActive(),
            category.getCreatedAt(),
            category.getUpdatedAt()
        );
    }

    static FeeResponses.Rate toResponse(FeeRate rate) {
        return new FeeResponses.Rate(
            rate.getId(),
            rate.getFeeCategory().getId(),
            rate.getUnitPrice(),
            rate.getEffectiveFrom(),
            rate.getEffectiveTo(),
            rate.getCreatedAt()
        );
    }

    static UtilityReadingResponse toResponse(UtilityReading reading) {
        java.math.BigDecimal consumption = reading.getConsumption() == null
            ? reading.getCurrentReading().subtract(reading.getPreviousReading())
            : reading.getConsumption();
        return new UtilityReadingResponse(
            reading.getId(),
            reading.getApartment().getId(),
            reading.getFeeCategory().getId(),
            reading.getBillingPeriod(),
            reading.getPreviousReading(),
            reading.getCurrentReading(),
            consumption,
            reading.getRecordedBy() == null ? null : reading.getRecordedBy().getId(),
            reading.getRecordedAt(),
            reading.getNotes()
        );
    }

    static ResidentResponses.Resident toResponse(Resident resident, java.util.List<ApartmentResident> links) {
        return new ResidentResponses.Resident(
            resident.getId(),
            resident.getUser() == null ? null : resident.getUser().getId(),
            resident.getFullName(), resident.getPhone(), resident.getEmail(), resident.getIdentityNumber(),
            resident.getDateOfBirth(), resident.getEmergencyContactName(), resident.getEmergencyContactPhone(),
            links.stream().map(ServiceResponseMapper::toResponse).toList(), resident.getCreatedAt(), resident.getUpdatedAt()
        );
    }

    static ResidentResponses.ApartmentLink toResponse(ApartmentResident link) {
        return new ResidentResponses.ApartmentLink(
            link.getApartment().getId(), link.getApartment().getApartmentNumber(),
            link.getApartment().getBuilding().getId(), enumValue(
                com.ducvm.backend.enums.ResidentRelationship.class, link.getRelationship()),
            link.isPrimary(), link.getStartDate(), link.getEndDate()
        );
    }

    static MaintenanceResponse toResponse(MaintenanceRequest request) {
        return new MaintenanceResponse(
            request.getId(), request.getApartment().getId(),
            request.getResident() == null ? null : request.getResident().getId(),
            request.getTitle(), request.getDescription(), request.getCategory(),
            enumValue(com.ducvm.backend.enums.MaintenancePriority.class, request.getPriority()),
            enumValue(com.ducvm.backend.enums.MaintenanceStatus.class, request.getStatus()),
            request.getAssignedTo() == null ? null : request.getAssignedTo().getId(),
            request.getResolutionNotes(), request.getSubmittedAt(), request.getResolvedAt(),
            request.getCreatedAt(), request.getUpdatedAt()
        );
    }

    static NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
            notification.getId(), notification.getTitle(), notification.getMessage(),
            enumValue(com.ducvm.backend.enums.NotificationType.class, notification.getType()),
            notification.isRead(), notification.getReadAt(), notification.getCreatedAt()
        );
    }

    static AuditLogResponse toResponse(AuditLog log) {
        return new AuditLogResponse(
            log.getId(), log.getUser() == null ? null : log.getUser().getId(), log.getAction(),
            log.getEntityType(), log.getEntityId(), log.getOldValues(), log.getNewValues(),
            log.getIpAddress(), log.getUserAgent(), log.getCreatedAt()
        );
    }

    static UserResponse toResponse(User user) {
        return new UserResponse(
            user.getId(), enumValue(com.ducvm.backend.enums.RoleName.class, user.getRole().getName()),
            user.getEmail(), user.getFullName(), user.getPhone(), user.getAvatarUrl(),
            enumValue(com.ducvm.backend.enums.UserStatus.class, user.getStatus()),
            user.getEmailVerifiedAt(), user.getLastLoginAt(), user.getCreatedAt(), user.getUpdatedAt()
        );
    }

    static InvoiceResponses.Invoice toResponse(
        Invoice invoice,
        java.util.List<InvoiceItem> items,
        java.math.BigDecimal paidAmount
    ) {
        return new InvoiceResponses.Invoice(
            invoice.getId(), invoice.getApartment().getId(), invoice.getApartment().getApartmentNumber(),
            invoice.getApartment().getBuilding().getId(), invoice.getBillingPeriod(), invoice.getIssueDate(),
            invoice.getDueDate(), invoice.getSubtotal(), invoice.getDiscountAmount(), invoice.getTotalAmount(),
            paidAmount, invoice.getTotalAmount().subtract(paidAmount), Constant.CURRENCY_VND,
            enumValue(com.ducvm.backend.enums.InvoiceStatus.class, invoice.getStatus()), invoice.getNotes(),
            items.stream().map(item -> new InvoiceResponses.Item(
                item.getId(), item.getFeeCategory() == null ? null : item.getFeeCategory().getId(),
                item.getDescription(), item.getQuantity(), item.getUnitPrice(), item.getAmount(),
                item.getUtilityReading() == null ? null : item.getUtilityReading().getId()
            )).toList(), invoice.getIssuedAt(), invoice.getCreatedAt(), invoice.getUpdatedAt()
        );
    }

    static DebtResponses.InvoiceBalance toBalance(Invoice invoice, java.math.BigDecimal paidAmount) {
        return new DebtResponses.InvoiceBalance(
            invoice.getId(), invoice.getApartment().getId(), invoice.getApartment().getApartmentNumber(),
            invoice.getTotalAmount(), paidAmount, invoice.getTotalAmount().subtract(paidAmount), Constant.CURRENCY_VND,
            enumValue(com.ducvm.backend.enums.InvoiceStatus.class, invoice.getStatus())
        );
    }

    static PaymentResponses.Payment toResponse(Payment payment) {
        var proof = payment.getProofAttachment();
        return new PaymentResponses.Payment(
            payment.getId(), payment.getInvoice().getId(), payment.getInvoice().getApartment().getApartmentNumber(),
            payment.getAmount(), payment.getCurrency(),
            enumValue(com.ducvm.backend.enums.PaymentMethod.class, payment.getMethod()),
            enumValue(com.ducvm.backend.enums.PaymentStatus.class, payment.getStatus()),
            proof == null ? null : new PaymentResponses.Attachment(
                proof.getId(), proof.getFileName(), proof.getMimeType(), proof.getSizeBytes(),
                proof.getUploadedBy().getId(), proof.getCreatedAt()
            ),
            payment.getProviderTransactionId(), payment.getPaidAt(),
            payment.getConfirmedBy() == null ? null : payment.getConfirmedBy().getId(), payment.getCreatedAt()
        );
    }

    private static <E extends Enum<E> & com.ducvm.backend.enums.CodedEnum> E enumValue(
        Class<E> enumType,
        String value
    ) {
        for (E candidate : enumType.getEnumConstants()) {
            if (candidate.getValue().equals(value)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unsupported " + enumType.getSimpleName() + " value: " + value);
    }
}
