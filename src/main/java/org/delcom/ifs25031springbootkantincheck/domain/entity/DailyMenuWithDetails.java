package org.delcom.ifs25031springbootkantincheck.domain.entity;

public record DailyMenuWithDetails(
        long dailyMenuId,
        long menuId,
        String tanggal,
        DailyMenuStatus dailyStatus,
        String namaMenu,
        String deskripsi,
        String kategori,
        int harga,
        String foto,
        AvailabilityStatus statusKetersediaan,
        int selectionCount
) {
}
