package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.util.List;

public record DashboardSummary(
        String tanggal,
        Stats stats,
        SelectionPeriodEntity period,
        List<DailyMenuWithDetails> todayMenus,
        List<MenuDistributionItem> distribution,
        List<SelectionRecordDetail> recentSelections,
        List<DailyTrendItem> weeklyTrend
) {
    public record Stats(
            int menuAktif,
            int pilihanHariIni,
            int pilihanDeltaPercent,
            int belumMemilih,
            int belumMemilihDeltaPercent,
            int totalMahasiswa,
            String menuTerpopuler,
            int menuTerpopulerCount
    ) {
    }
}
