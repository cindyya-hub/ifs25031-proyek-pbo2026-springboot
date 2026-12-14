package org.delcom.ifs25031springbootkantincheck.adapter.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BcryptPasswordHasherTest {

    private final BcryptPasswordHasher hasher = new BcryptPasswordHasher();

    @Test
    void hashIsSaltedAndVerifiable() {
        String first = hasher.hash("admin123");
        String second = hasher.hash("admin123");

        assertThat(first).startsWith("$2");
        assertThat(first).isNotEqualTo(second);
        assertThat(hasher.verify("admin123", first)).isTrue();
        assertThat(hasher.verify("salah", first)).isFalse();
    }

    @Test
    void verifyRejectsMissingOrMalformedHashes() {
        assertThat(hasher.verify(null, "$2a$10$abcdefghijklmnopqrstuv")).isFalse();
        assertThat(hasher.verify("admin123", null)).isFalse();
        assertThat(hasher.verify("admin123", "  ")).isFalse();
        assertThat(hasher.verify("admin123", "bukan-hash-bcrypt")).isFalse();
    }
}
