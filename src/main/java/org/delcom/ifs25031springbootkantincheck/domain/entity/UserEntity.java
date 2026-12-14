package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.time.Instant;

public record UserEntity(
        long id,
        String uid,
        String nama,
        String username,
        String email,
        String passwordHash,
        UserRole role,
        Instant createdAt
) {
}
