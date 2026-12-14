package org.delcom.ifs25031springbootkantincheck.domain.entity;

public record DailyMenuEntity(
        long id,
        long menuId,
        String tanggal,
        DailyMenuStatus status
) {
}
