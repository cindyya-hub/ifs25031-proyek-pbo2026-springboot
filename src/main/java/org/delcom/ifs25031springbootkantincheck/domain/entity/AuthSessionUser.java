package org.delcom.ifs25031springbootkantincheck.domain.entity;

public record AuthSessionUser(
        long id,
        String nama,
        String username,
        String email,
        UserRole role,
        Long studentId,
        String nim,
        String prodi
) {
}
