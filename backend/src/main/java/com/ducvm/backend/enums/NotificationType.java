package com.ducvm.backend.enums;

public enum NotificationType implements CodedEnum {
    GENERAL("GENERAL"),
    INVOICE("INVOICE"),
    PAYMENT("PAYMENT"),
    MAINTENANCE("MAINTENANCE"),
    SYSTEM("SYSTEM");

    private final String value;

    NotificationType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
