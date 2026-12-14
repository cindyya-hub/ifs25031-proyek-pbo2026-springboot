package org.delcom.ifs25031springbootkantincheck.domain.entity;

public record DailyTrendItem(
        String tanggal,
        String hari,
        int count,
        String topMenu,
        int deltaFromPrev
) {
}
