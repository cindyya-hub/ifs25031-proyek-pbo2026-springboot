package org.delcom.ifs25031springbootkantincheck.adapter.security;

import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class HmacTokenServiceTest {

    private static final String SECRET = "rahasia-uji-yang-panjang-123456";

    @Test
    void signAndVerifyRoundTrip() {
        HmacTokenService service = new HmacTokenService(SECRET);
        String token = service.sign(42L, UserRole.ADMIN, 60);

        Optional<AuthUseCase.SessionPayload> payload = service.verify(token);

        assertThat(payload).isPresent();
        assertThat(payload.get().userId()).isEqualTo(42L);
        assertThat(payload.get().role()).isEqualTo(UserRole.ADMIN);
        assertThat(payload.get().exp()).isGreaterThan(System.currentTimeMillis() / 1000);
    }

    @Test
    void rejectsExpiredTokens() {
        HmacTokenService service = new HmacTokenService(SECRET);
        String token = service.sign(1L, UserRole.STUDENT, -10);

        assertThat(service.verify(token)).isEmpty();
    }

    @Test
    void rejectsTamperedTokens() {
        HmacTokenService service = new HmacTokenService(SECRET);
        String token = service.sign(1L, UserRole.ADMIN, 60);
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThat(service.verify(tampered)).isEmpty();
        assertThat(service.verify("invalid")).isEmpty();
        assertThat(service.verify("")).isEmpty();
        assertThat(service.verify(null)).isEmpty();
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        HmacTokenService first = new HmacTokenService(SECRET);
        HmacTokenService second = new HmacTokenService("rahasia-lain-yang-juga-panjang");

        assertThat(second.verify(first.sign(7L, UserRole.ADMIN, 60))).isEmpty();
    }

    @Test
    void generatesRandomSecretWhenEnvironmentSecretIsTooShort() {
        HmacTokenService service = new HmacTokenService("pendek");
        String token = service.sign(3L, UserRole.STUDENT, 60);

        assertThat(service.verify(token)).isPresent();
    }
}
