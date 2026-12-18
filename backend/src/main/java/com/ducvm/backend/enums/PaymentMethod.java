package com.ducvm.backend.enums;

public enum PaymentMethod implements CodedEnum {
    STRIPE("STRIPE"),
    MANUAL("MANUAL");

    private final String value;

    PaymentMethod(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
