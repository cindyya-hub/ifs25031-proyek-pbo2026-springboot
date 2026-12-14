package org.delcom.ifs25031springbootkantincheck.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Utilitas tanggal/waktu WIB. Domain tidak bergantung pada framework apa pun.
 */
public final class DomainDateUtils {

    public static final ZoneId WIB = ZoneId.of("Asia/Jakarta");

    private static final String[] SHORT_DAY_NAMES_ID = {
            "Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"
    };

    private static final String[] MONTHS_ID = {
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    private static final String[] FULL_DAY_NAMES_ID = {
            "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"
    };

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private DomainDateUtils() {
    }

    public static String getTodayWIB() {
        return LocalDate.now(WIB).toString();
    }

    public static String getCurrentTimeWIB() {
        return TIME_FORMAT.format(Instant.now().atZone(WIB));
    }

    public static String shiftDate(String dateStr, int offsetDays) {
        return LocalDate.parse(dateStr).plusDays(offsetDays).toString();
    }

    public static String getShortDayNameId(String dateStr) {
        return SHORT_DAY_NAMES_ID[LocalDate.parse(dateStr).getDayOfWeek().getValue() % 7];
    }

    public static String formatLongDateId(String dateStr) {
        LocalDate date = LocalDate.parse(dateStr);
        return FULL_DAY_NAMES_ID[date.getDayOfWeek().getValue() % 7]
                + ", " + date.getDayOfMonth()
                + " " + MONTHS_ID[date.getMonthValue() - 1]
                + " " + date.getYear();
    }

    public static String formatTimeWIB(Instant instant) {
        if (instant == null) {
            return "--:--";
        }
        return TIME_FORMAT.format(instant.atZone(WIB));
    }
}
