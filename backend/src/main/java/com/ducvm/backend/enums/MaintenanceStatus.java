package com.ducvm.backend.enums;

public enum MaintenanceStatus implements CodedEnum {
    SUBMITTED("SUBMITTED"),
    IN_PROGRESS("IN_PROGRESS"),
    RESOLVED("RESOLVED"),
    REJECTED("REJECTED");

    private final String value;

    MaintenanceStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
