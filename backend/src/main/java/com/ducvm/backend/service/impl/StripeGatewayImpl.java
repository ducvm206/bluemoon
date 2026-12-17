package com.ducvm.backend.service.impl;

import com.ducvm.backend.config.StripeProperties;
import com.ducvm.backend.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class StripeGatewayImpl implements StripeGateway {
    private static final Duration SIGNATURE_TOLERANCE = Duration.ofMinutes(5);

    private final StripeProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient = RestClient.create();

    @Override
    public Checkout createCheckout(String paymentId, long amountVnd, String description) {
        if (properties.getSecretKey() == null || properties.getSecretKey().isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Stripe Checkout is not configured");
        }
        var form = new LinkedMultiValueMap<String, String>();
        form.add("mode", "payment");
        form.add("success_url", properties.getSuccessUrl() + "?session_id={CHECKOUT_SESSION_ID}");
        form.add("cancel_url", properties.getCancelUrl());
        form.add("client_reference_id", paymentId);
        form.add("metadata[payment_id]", paymentId);
        form.add("line_items[0][quantity]", "1");
        form.add("line_items[0][price_data][currency]", "vnd");
        form.add("line_items[0][price_data][unit_amount]", Long.toString(amountVnd));
        form.add("line_items[0][price_data][product_data][name]", description);
        try {
            var response = restClient.post().uri("https://api.stripe.com/v1/checkout/sessions")
                .headers(headers -> headers.setBearerAuth(properties.getSecretKey()))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve().body(tools.jackson.databind.JsonNode.class);
            if (response == null || response.path("id").asText().isBlank()
                || response.path("url").asText().isBlank()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Stripe returned an invalid checkout session");
            }
            long expiry = response.path("expires_at").asLong(Instant.now().plus(Duration.ofMinutes(30)).getEpochSecond());
            return new Checkout(response.path("id").asText(), response.path("url").asText(),
                OffsetDateTime.ofInstant(Instant.ofEpochSecond(expiry), ZoneOffset.UTC));
        } catch (ApiException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not create a Stripe Checkout session");
        }
    }

    @Override
    public Event verifyAndReadEvent(String signature, String rawPayload) {
        verifySignature(signature, rawPayload);
        try {
            var root = objectMapper.readTree(rawPayload);
            var session = root.path("data").path("object");
            return new Event(
                root.path("id").asText(), root.path("type").asText(), session.path("id").asText(),
                session.path("payment_status").asText(), session.path("amount_total").asLong(),
                session.path("currency").asText(), session.path("payment_intent").asText()
            );
        } catch (RuntimeException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Stripe webhook payload is malformed");
        }
    }

    private void verifySignature(String signature, String payload) {
        if (properties.getWebhookSecret() == null || properties.getWebhookSecret().isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Stripe webhook verification is not configured");
        }
        if (signature == null || signature.isBlank() || payload == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Stripe signature and payload are required");
        }
        String timestamp = null;
        String[] signatures = signature.split(",");
        for (String item : signatures) {
            String[] parts = item.split("=", 2);
            if (parts.length == 2 && "t".equals(parts[0])) timestamp = parts[1];
        }
        if (timestamp == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Stripe signature is invalid");
        long epoch;
        try {
            epoch = Long.parseLong(timestamp);
        } catch (NumberFormatException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Stripe signature is invalid");
        }
        if (Duration.between(Instant.ofEpochSecond(epoch), Instant.now()).abs().compareTo(SIGNATURE_TOLERANCE) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Stripe signature has expired");
        }
        String signedPayload = timestamp + "." + payload;
        String expected = hmac(signedPayload);
        boolean valid = Arrays.stream(signatures).map(value -> value.split("=", 2))
            .anyMatch(parts -> parts.length == 2 && "v1".equals(parts[0])
                && MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), parts[1].getBytes(StandardCharsets.US_ASCII)));
        if (!valid) throw new ApiException(HttpStatus.BAD_REQUEST, "Stripe signature verification failed");
    }

    private String hmac(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getWebhookSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return java.util.HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is not available", exception);
        }
    }
}
