package org.delcom.ifs25031springbootkantincheck.adapter.security;

import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Password di-hash dengan BCrypt (salted + adaptive), bukan SHA-256/MD5.
 */
public class BcryptPasswordHasher implements AuthUseCase.PasswordHasher {

    private final BCryptPasswordEncoder encoder;

    public BcryptPasswordHasher() {
        this(new BCryptPasswordEncoder());
    }

    public BcryptPasswordHasher(BCryptPasswordEncoder encoder) {
        this.encoder = encoder;
    }

    @Override
    public String hash(String raw) {
        return encoder.encode(raw);
    }

    @Override
    public boolean verify(String raw, String storedHash) {
        if (raw == null || storedHash == null || storedHash.isBlank()) {
            return false;
        }
        try {
            return encoder.matches(raw, storedHash);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
