package com.ducvm.backend.dto.response;

import com.ducvm.backend.util.Constant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.List;

public final class DashboardResponses {
    private DashboardResponses() {}

    public record Manager(
        @PositiveOrZero long apartmentCount,
        @PositiveOrZero long occupiedApartmentCount,
        @PositiveOrZero long residentCount,
        @NotNull @DecimalMin("0.00") BigDecimal monthlyRevenue,
        @NotNull @DecimalMin("0.00") BigDecimal totalOutstanding,
        @PositiveOrZero long unpaidInvoiceCount,
        @NotNull @DecimalMin("0.00") BigDecimal monthlyCollectionRate,
        @NotBlank @Pattern(regexp = Constant.CURRENCY_VND) String currency
    ) {}

    public record Resident(
        @NotNull List<@NotNull @Valid ApartmentResponse> apartments,
        @NotNull @Valid List<InvoiceResponses.Invoice> currentInvoices,
        @NotNull @DecimalMin("0.00") BigDecimal totalDue,
        @PositiveOrZero long unreadNotificationCount,
        @NotBlank @Pattern(regexp = Constant.CURRENCY_VND) String currency
    ) {}
}
