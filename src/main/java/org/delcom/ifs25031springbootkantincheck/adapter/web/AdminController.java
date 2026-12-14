package org.delcom.ifs25031springbootkantincheck.adapter.web;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AIAnalysisResult;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DashboardSummary;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionPeriodEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.framework.web.JsonBody;
import org.delcom.ifs25031springbootkantincheck.framework.web.RequireRole;
import org.delcom.ifs25031springbootkantincheck.usecase.AIInsightsUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.DashboardStatsUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.SelectionUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequireRole(UserRole.ADMIN)
public class AdminController {

    private final DashboardStatsUseCase dashboardStatsUseCase;
    private final SelectionUseCase selectionUseCase;
    private final AIInsightsUseCase aiInsightsUseCase;

    public AdminController(
            DashboardStatsUseCase dashboardStatsUseCase,
            SelectionUseCase selectionUseCase,
            AIInsightsUseCase aiInsightsUseCase
    ) {
        this.dashboardStatsUseCase = dashboardStatsUseCase;
        this.selectionUseCase = selectionUseCase;
        this.aiInsightsUseCase = aiInsightsUseCase;
    }

    @GetMapping("/dashboard/summary")
    public DashboardSummary dashboardSummary(
            @RequestParam(value = "tanggal", required = false) String tanggal
    ) {
        return dashboardStatsUseCase.getDashboardSummary(tanggal);
    }

    @GetMapping("/admin/selections")
    public Map<String, Object> adminSelections(
            @RequestParam(value = "tanggal", required = false) String tanggal,
            @RequestParam(value = "search", required = false) String search
    ) {
        var overview = selectionUseCase.getAdminSelectionsOverview(tanggal, search);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("tanggal", overview.tanggal());
        response.put("period", overview.period());
        response.put("selected", overview.selected());
        response.put("unselectedStudents", overview.unselectedStudents());
        return response;
    }

    @PutMapping("/admin/selection-period")
    public Map<String, Object> updateSelectionPeriod(
            @RequestBody(required = false) JsonNode body
    ) {
        String tanggal = JsonBody.textOrNull(body, "tanggal");
        String waktuMulai = JsonBody.textOrNull(body, "waktuMulai");
        String waktuSelesai = JsonBody.textOrNull(body, "waktuSelesai");

        SelectionPeriodEntity period = selectionUseCase.updatePeriod(
                tanggal == null ? DomainDateUtils.getTodayWIB() : tanggal,
                waktuMulai == null ? "06:00" : waktuMulai,
                waktuSelesai == null ? "22:00" : waktuSelesai,
                JsonBody.text(body, "status").equals("CLOSED")
                        ? PeriodStatus.CLOSED
                        : PeriodStatus.OPEN
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("period", period);
        return response;
    }

    @GetMapping("/admin/history")
    public Map<String, Object> history(
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate,
            @RequestParam(value = "menuId", required = false) String menuId,
            @RequestParam(value = "search", required = false) String search
    ) {
        List<SelectionRecordDetail> records = selectionUseCase.getHistory(
                blankToNull(startDate),
                blankToNull(endDate),
                parseMenuId(menuId),
                search
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("records", records);
        return response;
    }

    @PostMapping("/admin/ai-insights")
    public Map<String, Object> aiInsights() {
        AIAnalysisResult insights = aiInsightsUseCase.generateInsights();
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("insights", insights);
        return response;
    }

    private static String blankToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private static Long parseMenuId(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
