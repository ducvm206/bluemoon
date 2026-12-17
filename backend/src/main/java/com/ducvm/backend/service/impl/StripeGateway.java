package com.ducvm.backend.service.impl;

import java.time.OffsetDateTime;

public interface StripeGateway {
    Checkout createCheckout(String paymentId, long amountVnd, String description);

    Event verifyAndReadEvent(String signature, String rawPayload);

    record Checkout(String sessionId, String checkoutUrl, OffsetDateTime expiresAt) {}

    record Event(String id, String type, String sessionId, String paymentStatus,
                 long amountVnd, String currency, String paymentIntentId) {}
}
