package com.ducvm.backend.enums;

public enum ResidentRelationship implements CodedEnum {
    OWNER("OWNER"),
    TENANT("TENANT"),
    FAMILY_MEMBER("FAMILY_MEMBER"),
    OTHER("OTHER");

    private final String value;

    ResidentRelationship(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
