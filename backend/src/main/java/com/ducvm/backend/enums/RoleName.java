package com.ducvm.backend.enums;

public enum RoleName implements CodedEnum {
    ADMIN("ADMIN", "System administrator"),
    MANAGER("MANAGER", "Apartment/building manager"),
    RESIDENT("RESIDENT", "Apartment resident");

    private final String value;

    private final String description;

    RoleName(String value, String description) {
        this.value = value;
        this.description = description;
    }

    public String getValue() {
        return value;
    }

    public String getDescription() {
        return description;
    }
}
