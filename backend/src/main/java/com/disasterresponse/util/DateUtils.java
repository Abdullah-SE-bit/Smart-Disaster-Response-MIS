package com.disasterresponse.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Date/time utility helpers used across services and reporting.
 */
public final class DateUtils {
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    public static String format(LocalDateTime dt) {
        return (dt != null) ? dt.format(DISPLAY_FORMAT) : "—";
    }

    public static LocalDateTime startOfMonth() {
        return LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
    }

    public static LocalDateTime endOfToday() {
        return LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
    }

    private DateUtils() {}
}
