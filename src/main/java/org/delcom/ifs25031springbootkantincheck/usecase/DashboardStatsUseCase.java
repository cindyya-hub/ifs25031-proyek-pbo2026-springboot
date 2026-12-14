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

        int pilihanHariIni = todaySelections.size();
        int belumMemilih = (int) Math.max(0, totalMahasiswa - pilihanHariIni);
        long yesterdayUnselected = Math.max(0, totalMahasiswa - yesterdayCount);

        List<MenuCount> sortedMenus = countSelectionsByMenu(todaySelections);
        MenuCount topMenu = sortedMenus.isEmpty() ? null : sortedMenus.get(0);

        DashboardSummary.Stats stats = new DashboardSummary.Stats(
                (int) countActiveMenus(todayMenus),
                pilihanHariIni,
                deltaPercentAgainstYesterday(pilihanHariIni, yesterdayCount),
                belumMemilih,
                deltaPercentUnselected(belumMemilih, yesterdayUnselected),
                (int) totalMahasiswa,
                topMenu != null ? topMenu.namaMenu : "Belum Ada",
                topMenu != null ? topMenu.count : 0
        );

        return new DashboardSummary(
                today,
                stats,
                period,
                todayMenus,
                buildDistribution(sortedMenus),
                todaySelections.stream().limit(8).toList(),
                buildWeeklyTrend(today, rangeCounts)
        );
    }

    private static long countActiveMenus(List<DailyMenuWithDetails> todayMenus) {
        return todayMenus.stream()
                .filter(menu -> menu.dailyStatus() == DailyMenuStatus.AKTIF
                        && menu.statusKetersediaan() == AvailabilityStatus.TERSEDIA)
                .count();
    }

    private static int deltaPercentAgainstYesterday(int todayCount, long yesterdayCount) {
        if (yesterdayCount > 0) {
            return (int) Math.round(((double) (todayCount - yesterdayCount)
                    / yesterdayCount) * 100);
        }
        return todayCount > 0 ? 100 : 0;
    }

    private static int deltaPercentUnselected(int unselected, long yesterdayUnselected) {
        if (yesterdayUnselected > 0) {
            return (int) Math.round(((double) (unselected - yesterdayUnselected)
                    / yesterdayUnselected) * 100);
        }
        return 0;
    }

    private static List<MenuCount> countSelectionsByMenu(List<SelectionRecordDetail> selections) {
        Map<Long, MenuCount> countsByMenu = new LinkedHashMap<>();
        for (SelectionRecordDetail selection : selections) {
            countsByMenu.computeIfAbsent(selection.menuId(),
                    key -> new MenuCount(selection.menuId(), selection.namaMenu(), 0)).count += 1;
        }

        List<MenuCount> sortedMenus = new ArrayList<>(countsByMenu.values());
        sortedMenus.sort(Comparator.comparingInt((MenuCount item) -> item.count).reversed());
        return sortedMenus;
    }

    private static List<MenuDistributionItem> buildDistribution(List<MenuCount> sortedMenus) {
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
        return distribution;
    }

    private static List<DailyTrendItem> buildWeeklyTrend(
            String today,
            List<MenuSelectionRepository.DailyMenuCount> rangeCounts
    ) {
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
        return weeklyTrend;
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
