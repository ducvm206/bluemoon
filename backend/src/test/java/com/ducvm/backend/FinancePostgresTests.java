package com.ducvm.backend;

import com.ducvm.backend.repository.FeeRateRepository;
import com.ducvm.backend.repository.InvoiceRepository;
import com.ducvm.backend.service.DashboardService;
import com.ducvm.backend.service.PaymentService;
import com.ducvm.backend.service.impl.StripeGateway;
import java.time.OffsetDateTime;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class FinancePostgresTests {
    @Autowired JdbcTemplate db;
    @Autowired DashboardService dashboards;
    @Autowired InvoiceRepository invoices;
    @Autowired FeeRateRepository rates;
    @Autowired PaymentService payments;
    @MockitoBean StripeGateway stripe;

    @Test
    void residentBalanceUsesApartmentIdAndPeriodFilterWorks() {
        UUID user = UUID.randomUUID();
        UUID resident = UUID.randomUUID();
        UUID building = UUID.randomUUID();
        UUID apartment = UUID.randomUUID();
        LocalDate period = LocalDate.now().withDayOfMonth(1);
        db.update("""
            insert into users(id, role_id, full_name, email, password_hash)
            select ?, id, 'Test', ?, 'unused' from roles where name = 'RESIDENT'
            """, user, user + "@example.test");
        db.update("insert into residents(id, user_id, full_name) values (?, ?, 'Test')", resident, user);
        db.update("insert into buildings(id, name, address) values (?, ?, 'Test')", building, building.toString());
        db.update("insert into apartments(id, building_id, apartment_number) values (?, ?, 'A101')", apartment, building);
        db.update("""
            insert into apartment_residents(apartment_id, resident_id, start_date)
            values (?, ?, current_date)
            """, apartment, resident);
        db.update("""
            insert into invoices(apartment_id, billing_period, due_date, subtotal, total_amount, status)
            values (?, ?, current_date + 15, 500000, 500000, 'ISSUED')
            """, apartment, period);
        var page = invoices.searchInvoicesForActor(apartment, building, null, period, period,
            null, user, PageRequest.of(0, 10));
        assertEquals(1, page.getTotalElements());
        assertEquals(0, dashboards.getResidentDashboard(user).totalDue().compareTo(new BigDecimal("500000")));

        UUID invoice = page.getContent().get(0).getId();
        String session = "cs_test_" + UUID.randomUUID();
        String event = "evt_" + UUID.randomUUID();
        when(stripe.createCheckout(anyString(), eq(500000L), anyString()))
            .thenReturn(new StripeGateway.Checkout(session, "https://example.test", OffsetDateTime.now().plusMinutes(30)));
        payments.createStripeCheckoutSession(invoice, user, BigDecimal.valueOf(500000));
        assertEquals(0, dashboards.getResidentDashboard(user).totalDue().compareTo(BigDecimal.valueOf(500000)));
        when(stripe.verifyAndReadEvent("test", "completed"))
            .thenReturn(new StripeGateway.Event(event, "checkout.session.completed", session,
                "paid", 500000, "vnd", "pi_" + UUID.randomUUID()));
        payments.processStripeWebhook("test", "completed");
        payments.processStripeWebhook("test", "completed");
        assertEquals(0, dashboards.getResidentDashboard(user).totalDue().signum());
        assertEquals(1, db.queryForObject("select count(*) from stripe_webhook_events where stripe_event_id = ?",
            Integer.class, event));
        assertEquals("PAID", invoices.findById(invoice).orElseThrow().getStatus());
        db.update("update apartment_residents set end_date = current_date where resident_id = ?", resident);
        assertTrue(payments.findPaymentHistory(user, PageRequest.of(0, 10)).isEmpty());
    }

    @Test
    void ratesIncludeBothEndpointsAndSupportOpenEndedDates() {
        UUID fee = UUID.randomUUID();
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = start.plusDays(30);
        db.update("insert into fee_categories(id, name) values (?, ?)", fee, fee.toString());
        db.update("""
            insert into fee_rates(fee_category_id, unit_price, effective_from, effective_to)
            values (?, 5000, ?, ?)
            """, fee, start, end);
        assertTrue(rates.existsOverlappingRate(fee, start.minusDays(1), start));
        assertTrue(rates.existsOverlappingRate(fee, end, null));
        assertFalse(rates.existsOverlappingRate(fee, end.plusDays(1), null));
    }
}
