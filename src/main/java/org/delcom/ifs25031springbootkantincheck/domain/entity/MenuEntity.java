package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.time.Instant;

public record MenuEntity(
        long id,
        String namaMenu,
        String deskripsi,
        String kategori,
        int harga,
        String foto,
        AvailabilityStatus statusKetersediaan,
        Instant createdAt
) {
}
