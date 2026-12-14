package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.util.List;

public record StudentOverview(
        String today,
        SelectionPeriodEntity period,
        SelectionRecordDetail todaySelection,
        List<SelectionRecordDetail> history,
        List<DailyMenuWithDetails> dailyMenus
) {
}
