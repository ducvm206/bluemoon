package com.ducvm.backend.enums;

public enum StripeEventStatus implements CodedEnum {
    PENDING("PENDING"),
    PROCESSED("PROCESSED"),
    FAILED("FAILED");

    private final String value;

    StripeEventStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
