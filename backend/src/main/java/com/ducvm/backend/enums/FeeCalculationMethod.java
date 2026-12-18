package com.ducvm.backend.enums;

public enum FeeCalculationMethod implements CodedEnum {
    FIXED("FIXED"),
    PER_UNIT("PER_UNIT"),
    MANUAL("MANUAL");

    private final String value;

    FeeCalculationMethod(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
