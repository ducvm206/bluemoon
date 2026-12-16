package com.ducvm.backend.enums;

public enum PaymentStatus implements CodedEnum {
    PENDING("PENDING"),
    AWAITING_APPROVAL("AWAITING_APPROVAL"),
    SUCCEEDED("SUCCEEDED"),
    REJECTED("REJECTED"),
    FAILED("FAILED"),
    CANCELLED("CANCELLED"),
    REFUNDED("REFUNDED");

    private final String value;

    PaymentStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
