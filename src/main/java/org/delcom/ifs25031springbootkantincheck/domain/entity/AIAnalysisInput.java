package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.util.List;

public record AIAnalysisInput(
        String tanggal,
        int totalStudents,
        int todaySelections,
        List<MenuInput> menus,
        List<DailyTrendItem> weeklyTrend,
        String prompt
) {
    public record MenuInput(
            String namaMenu,
            String kategori,
            int harga,
            AvailabilityStatus statusKetersediaan,
            int todayCount,
            int sevenDayCount
    ) {
    }
}
