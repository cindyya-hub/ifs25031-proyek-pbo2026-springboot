package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.time.Instant;

public record MenuSelectionEntity(
        long id,
        long studentId,
        long dailyMenuId,
        String tanggal,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
}
