package com.ducvm.backend.enums;

public enum InvoiceStatus implements CodedEnum {
    DRAFT("DRAFT"),
    ISSUED("ISSUED"),
    PARTIALLY_PAID("PARTIALLY_PAID"),
    PAID("PAID"),
    OVERDUE("OVERDUE"),
    CANCELLED("CANCELLED");

    private final String value;

    InvoiceStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
