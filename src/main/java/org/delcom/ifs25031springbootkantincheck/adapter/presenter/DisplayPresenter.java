package org.delcom.ifs25031springbootkantincheck.adapter.presenter;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Presenter kecil untuk memformat data domain menjadi teks yang ditampilkan view.
 * Tidak bergantung pada Vaadin maupun HTTP.
 */
public final class DisplayPresenter {

    private static final String[] MONTHS_SHORT_ID = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private DisplayPresenter() {
    }

    public static String rupiah(int amount) {
        return "Rp" + String.format(Locale.US, "%,d", amount).replace(',', '.');
    }

    public static String longDate(String isoDate) {
        if (isoDate == null || isoDate.isBlank()) {
            return "-";
        }
        try {
            return DomainDateUtils.formatLongDateId(isoDate);
        } catch (RuntimeException exception) {
            return isoDate;
        }
    }

    public static String shortDate(String isoDate) {
        if (isoDate == null || isoDate.isBlank()) {
            return "-";
        }
        try {
            LocalDate date = LocalDate.parse(isoDate);
            return date.getDayOfMonth() + " " + MONTHS_SHORT_ID[date.getMonthValue() - 1]
                    + " " + date.getYear();
        } catch (RuntimeException exception) {
            return isoDate;
        }
    }

    public static String timeWib(Instant instant) {
        if (instant == null) {
            return "--:--";
        }
        return TIME_FORMAT.format(instant.atZone(DomainDateUtils.WIB));
    }

    public static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        StringBuilder builder = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty() && builder.length() < 2) {
                builder.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return builder.isEmpty() ? "?" : builder.toString();
    }

    public static String availabilityLabel(AvailabilityStatus status) {
        return status == AvailabilityStatus.TERSEDIA ? "Tersedia" : "Habis";
    }

    public static String dailyMenuLabel(DailyMenuStatus status) {
        return status == DailyMenuStatus.AKTIF ? "Aktif" : "Nonaktif";
    }

    public static String periodLabel(PeriodStatus status) {
        return status == PeriodStatus.OPEN ? "Dibuka" : "Ditutup";
    }

    public static String signedPercent(int value) {
        return (value >= 0 ? "+" : "") + value + "%";
    }

    public static String sourceLabel(String source) {
        return "gemini".equalsIgnoreCase(source) ? "Gemini AI" : "Statistik Lokal";
    }
}
