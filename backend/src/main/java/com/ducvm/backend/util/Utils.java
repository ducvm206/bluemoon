package com.ducvm.backend.util;

import java.time.LocalDate;
import java.util.Locale;

public final class Utils {
    private Utils() {}

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isFirstDayOfMonth(LocalDate date) {
        return date == null || date.getDayOfMonth() == 1;
    }

    public static String csvEscape(Object value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.toString().replace("\"", "\"\"") + "\"";
    }
}
