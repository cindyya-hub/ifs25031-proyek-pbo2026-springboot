package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.time.Instant;

public record SelectionPeriodEntity(
        long id,
        String tanggal,
        String waktuMulai,
        String waktuSelesai,
        PeriodStatus status,
        Instant updatedAt
) {
}
