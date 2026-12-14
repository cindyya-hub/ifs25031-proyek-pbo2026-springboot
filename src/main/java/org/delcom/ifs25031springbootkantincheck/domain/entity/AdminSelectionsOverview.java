package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.util.List;

public record AdminSelectionsOverview(
        String tanggal,
        SelectionPeriodEntity period,
        List<SelectionRecordDetail> selected,
        List<UnselectedStudent> unselectedStudents
) {
}
