package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AIAnalysisInput;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AIAnalysisResult;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuWithDetails;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyTrendItem;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.repository.AIAnalyzerPort;
import org.delcom.ifs25031springbootkantincheck.domain.repository.DailyMenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuSelectionRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AIInsightsUseCase {

    private final MenuRepository menuRepo;
    private final DailyMenuRepository dailyMenuRepo;
    private final MenuSelectionRepository selectionRepo;
    private final StudentRepository studentRepo;
    private final AIAnalyzerPort aiAnalyzer;

    public AIInsightsUseCase(
            MenuRepository menuRepo,
            DailyMenuRepository dailyMenuRepo,
            MenuSelectionRepository selectionRepo,
            StudentRepository studentRepo,
            AIAnalyzerPort aiAnalyzer
    ) {
        this.menuRepo = menuRepo;
        this.dailyMenuRepo = dailyMenuRepo;
        this.selectionRepo = selectionRepo;
        this.studentRepo = studentRepo;
        this.aiAnalyzer = aiAnalyzer;
    }

    public AIAnalysisResult generateInsights() {
        return generateInsights(null);
    }

    public AIAnalysisResult generateInsights(String prompt) {
        String today = DomainDateUtils.getTodayWIB();
        String weekStart = DomainDateUtils.shiftDate(today, -6);

        List<MenuEntity> allMenus = menuRepo.findAll();
        List<DailyMenuWithDetails> todayMenus = dailyMenuRepo.findByDateWithDetails(today);
        long totalStudents = studentRepo.countAll();
        List<MenuSelectionRepository.DailyMenuCount> rangeCounts =
                selectionRepo.getDailyCountsInRange(weekStart, today);

        Map<Long, Integer> todayCountByMenu = new HashMap<>();
        int todaySelections = 0;
        for (DailyMenuWithDetails dailyMenu : todayMenus) {
            todayCountByMenu.put(dailyMenu.menuId(), dailyMenu.selectionCount());
            todaySelections += dailyMenu.selectionCount();
        }

        Map<Long, Integer> sevenDayCountByMenu = new HashMap<>();
        for (MenuSelectionRepository.DailyMenuCount row : rangeCounts) {
            sevenDayCountByMenu.merge(row.menuId(), row.count(), Integer::sum);
        }

        List<DailyTrendItem> weeklyTrend = new ArrayList<>();
        for (int i = -6; i <= 0; i++) {
            String dateKey = DomainDateUtils.shiftDate(today, i);
            List<MenuSelectionRepository.DailyMenuCount> dayRows = rangeCounts.stream()
                    .filter(row -> row.tanggal().equals(dateKey))
                    .toList();
            int count = dayRows.stream()
                    .mapToInt(MenuSelectionRepository.DailyMenuCount::count)
                    .sum();
            MenuSelectionRepository.DailyMenuCount top = dayRows.stream()
                    .max(Comparator.comparingInt(
                            MenuSelectionRepository.DailyMenuCount::count))
                    .orElse(null);
            int prevCount = weeklyTrend.isEmpty()
                    ? 0
                    : weeklyTrend.get(weeklyTrend.size() - 1).count();

            weeklyTrend.add(new DailyTrendItem(
                    dateKey,
                    DomainDateUtils.getShortDayNameId(dateKey),
                    count,
                    top != null ? top.namaMenu() : "-",
                    weeklyTrend.isEmpty() ? 0 : count - prevCount
            ));
        }

        List<AIAnalysisInput.MenuInput> menus = allMenus.stream()
                .map(menu -> new AIAnalysisInput.MenuInput(
                        menu.namaMenu(),
                        menu.kategori(),
                        menu.harga(),
                        menu.statusKetersediaan(),
                        todayCountByMenu.getOrDefault(menu.id(), 0),
                        sevenDayCountByMenu.getOrDefault(menu.id(), 0)
                ))
                .toList();

        AIAnalysisInput input = new AIAnalysisInput(
                today,
                (int) totalStudents,
                todaySelections,
                menus,
                weeklyTrend,
                prompt
        );

        return aiAnalyzer.analyzeMenuTrends(input);
    }
}
