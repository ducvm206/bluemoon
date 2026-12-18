package com.ducvm.backend.enums;

public enum ApartmentStatus implements CodedEnum {
    AVAILABLE("AVAILABLE"),
    OCCUPIED("OCCUPIED"),
    MAINTENANCE("MAINTENANCE");

    private final String value;

    ApartmentStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
