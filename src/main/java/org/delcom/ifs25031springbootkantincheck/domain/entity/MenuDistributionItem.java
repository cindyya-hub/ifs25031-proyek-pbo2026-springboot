package org.delcom.ifs25031springbootkantincheck.domain.entity;

public record MenuDistributionItem(
        long menuId,
        String namaMenu,
        int count,
        double percentage,
        String color
) {
}
