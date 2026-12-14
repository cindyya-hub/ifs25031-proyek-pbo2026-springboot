package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.time.Instant;

public record SelectionRecordDetail(
        long id,
        long studentId,
        String nim,
        String studentName,
        String prodi,
        long dailyMenuId,
        long menuId,
        String namaMenu,
        int harga,
        String foto,
        String tanggal,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
}
