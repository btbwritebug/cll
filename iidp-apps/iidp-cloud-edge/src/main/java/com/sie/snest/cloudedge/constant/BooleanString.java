package com.sie.snest.cloudedge.constant;

public enum BooleanString {

    FALSE("0"),
    TRUE("1");

    private final String value;

    BooleanString(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return this.value;
    }

    public static BooleanString fromString(String value) {
        switch (value) {
            case "0":
                return FALSE;
            case "1":
                return TRUE;
            default:
                throw new IllegalArgumentException("Invalid value for BooleanString: " + value);
        }
    }
}
