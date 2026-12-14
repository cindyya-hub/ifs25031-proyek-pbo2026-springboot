package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.time.Instant;

public record StudentEntity(
        long id,
        long userId,
        String nim,
        String nama,
        String prodi,
        Instant createdAt
) {
}
