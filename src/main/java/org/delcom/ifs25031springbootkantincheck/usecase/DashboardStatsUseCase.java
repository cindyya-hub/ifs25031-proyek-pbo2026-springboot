package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuWithDetails;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyTrendItem;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DashboardSummary;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuDistributionItem;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionPeriodEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;
import org.delcom.ifs25031springbootkantincheck.domain.repository.DailyMenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuSelectionRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardStatsUseCase {

    private static final String[] CHART_COLORS = {
            "#10B981", "#3B82F6", "#F59E0B", "#8B5CF6", "#EC4899", "#14B8A6"
    };

    private final DailyMenuRepository dailyMenuRepo;
    private final MenuSelectionRepository selectionRepo;
    private final StudentRepository studentRepo;
    private final SelectionUseCase selectionUseCase;

    public DashboardStatsUseCase(
            DailyMenuRepository dailyMenuRepo,
            MenuSelectionRepository selectionRepo,
            StudentRepository studentRepo,
            SelectionUseCase selectionUseCase
    ) {
        this.dailyMenuRepo = dailyMenuRepo;
        this.selectionRepo = selectionRepo;
        this.studentRepo = studentRepo;
        this.selectionUseCase = selectionUseCase;
    }

    public DashboardSummary getDashboardSummary(String tanggal) {
        String today = tanggal == null || tanggal.isBlank()
                ? DomainDateUtils.getTodayWIB()
                : tanggal.trim();
        String yesterday = DomainDateUtils.shiftDate(today, -1);
        String weekStart = DomainDateUtils.shiftDate(today, -6);

        List<DailyMenuWithDetails> todayMenus = dailyMenuRepo.findByDateWithDetails(today);
        List<SelectionRecordDetail> todaySelections = selectionRepo.findDetailsByDate(today);
        long yesterdayCount = selectionRepo.countByDate(yesterday);
        long totalMahasiswa = studentRepo.countAll();
        SelectionPeriodEntity period = selectionUseCase.getOrInitPeriod(today);
        List<MenuSelectionRepository.DailyMenuCount> rangeCounts =
                selectionRepo.getDailyCountsInRange(weekStart, today);

        long activeMenus = todayMenus.stream()
                .filter(menu -> menu.dailyStatus() == DailyMenuStatus.AKTIF
                        && menu.statusKetersediaan() == AvailabilityStatus.TERSEDIA)
                .count();

        int pilihanHariIni = todaySelections.size();
        int belumMemilih = (int) Math.max(0, totalMahasiswa - pilihanHariIni);
        long yesterdayUnselected = Math.max(0, totalMahasiswa - yesterdayCount);

        int pilihanDeltaPercent = yesterdayCount > 0
                ? (int) Math.round(((double) (pilihanHariIni - yesterdayCount)
                / yesterdayCount) * 100)
                : (pilihanHariIni > 0 ? 100 : 0);

        int belumMemilihDeltaPercent = yesterdayUnselected > 0
                ? (int) Math.round(((double) (belumMemilih - yesterdayUnselected)
                / yesterdayUnselected) * 100)
                : 0;

        Map<Long, MenuCount> countsByMenu = new LinkedHashMap<>();
        for (SelectionRecordDetail selection : todaySelections) {
            countsByMenu.compute(selection.menuId(), (key, existing) -> {
                if (existing == null) {
                    return new MenuCount(selection.menuId(), selection.namaMenu(), 1);
                }
                existing.count += 1;
                return existing;
            });
        }

        List<MenuCount> sortedMenus = new ArrayList<>(countsByMenu.values());
        sortedMenus.sort(Comparator.comparingInt((MenuCount item) -> item.count).reversed());

        int totalChoices = sortedMenus.stream().mapToInt(item -> item.count).sum();

        List<MenuDistributionItem> distribution = new ArrayList<>();
        for (int idx = 0; idx < sortedMenus.size(); idx++) {
            MenuCount item = sortedMenus.get(idx);
            double percentage = totalChoices > 0
                    ? Math.round(((double) item.count / totalChoices) * 100 * 10) / 10.0
                    : 0;
            distribution.add(new MenuDistributionItem(
                    item.menuId,
                    item.namaMenu,
                    item.count,
                    percentage,
                    CHART_COLORS[idx % CHART_COLORS.length]
            ));
        }

        MenuCount topMenu = sortedMenus.isEmpty() ? null : sortedMenus.get(0);

        List<DailyTrendItem> weeklyTrend = new ArrayList<>();
        for (int i = -6; i <= 0; i++) {
            String dateKey = DomainDateUtils.shiftDate(today, i);
            List<MenuSelectionRepository.DailyMenuCount> dayItems = rangeCounts.stream()
                    .filter(row -> row.tanggal().equals(dateKey))
                    .toList();
            int totalDayCount = dayItems.stream()
                    .mapToInt(MenuSelectionRepository.DailyMenuCount::count)
                    .sum();
            MenuSelectionRepository.DailyMenuCount dayTop = dayItems.stream()
                    .max(Comparator.comparingInt(
                            MenuSelectionRepository.DailyMenuCount::count))
                    .orElse(null);
            int prevCount = weeklyTrend.isEmpty()
                    ? 0
                    : weeklyTrend.get(weeklyTrend.size() - 1).count();

            weeklyTrend.add(new DailyTrendItem(
                    dateKey,
                    DomainDateUtils.getShortDayNameId(dateKey),
                    totalDayCount,
                    dayTop != null ? dayTop.namaMenu() : "-",
                    weeklyTrend.isEmpty() ? 0 : totalDayCount - prevCount
            ));
        }

        DashboardSummary.Stats stats = new DashboardSummary.Stats(
                (int) activeMenus,
                pilihanHariIni,
                pilihanDeltaPercent,
                belumMemilih,
                belumMemilihDeltaPercent,
                (int) totalMahasiswa,
                topMenu != null ? topMenu.namaMenu : "Belum Ada",
                topMenu != null ? topMenu.count : 0
        );

        return new DashboardSummary(
                today,
                stats,
                period,
                todayMenus,
                distribution,
                todaySelections.stream().limit(8).toList(),
                weeklyTrend
        );
    }

    private static final class MenuCount {
        private final long menuId;
        private final String namaMenu;
        private int count;

        private MenuCount(long menuId, String namaMenu, int count) {
            this.menuId = menuId;
            this.namaMenu = namaMenu;
            this.count = count;
        }
    }
}
