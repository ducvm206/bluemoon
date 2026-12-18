package com.ducvm.backend.enums;

public enum UserStatus implements CodedEnum {
    ACTIVE("ACTIVE"),
    LOCKED("LOCKED"),
    PENDING("PENDING");

    private final String value;

    UserStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
