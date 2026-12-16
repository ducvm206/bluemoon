package com.ducvm.backend.enums;

public enum MaintenancePriority implements CodedEnum {
    LOW("LOW"),
    MEDIUM("MEDIUM"),
    HIGH("HIGH"),
    URGENT("URGENT");

    private final String value;

    MaintenancePriority(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
