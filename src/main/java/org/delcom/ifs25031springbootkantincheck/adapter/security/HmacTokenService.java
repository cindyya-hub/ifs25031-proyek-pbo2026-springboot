package org.delcom.ifs25031springbootkantincheck.adapter.security;

import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Token sesi: base64url(payload).base64url(HMAC-SHA256(payload)).
 * Format ini sama dengan versi Node.js sehingga token lama tetap valid
 * selama SESSION_SECRET tidak berubah.
 */
public class HmacTokenService implements AuthUseCase.TokenService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Pattern USER_ID_PATTERN = Pattern.compile("\"userId\"\\s*:\\s*(\\d+)");
    private static final Pattern ROLE_PATTERN =
            Pattern.compile("\"role\"\\s*:\\s*\"(ADMIN|STUDENT)\"");
    private static final Pattern EXP_PATTERN = Pattern.compile("\"exp\"\\s*:\\s*(\\d+)");

    private final String secret;
    private final Base64.Encoder base64UrlEncoder = Base64.getUrlEncoder().withoutPadding();
    private final Base64.Decoder base64UrlDecoder = Base64.getUrlDecoder();

    public HmacTokenService(String secretFromEnv) {
        if (secretFromEnv != null && secretFromEnv.trim().length() >= 16) {
            this.secret = secretFromEnv.trim();
        } else {
            byte[] randomSecret = new byte[32];
            new SecureRandom().nextBytes(randomSecret);
            this.secret = HexFormat.of().formatHex(randomSecret);
        }
    }

    @Override
    public String sign(long userId, UserRole role, int ttlSeconds) {
        long exp = Instant.now().getEpochSecond() + ttlSeconds;
        String payload = "{\"userId\":" + userId
                + ",\"role\":\"" + role.name()
                + "\",\"exp\":" + exp + "}";
        String encoded = base64UrlEncoder.encodeToString(
                payload.getBytes(StandardCharsets.UTF_8));
        return encoded + "." + signature(encoded);
    }

    @Override
    public Optional<AuthUseCase.SessionPayload> verify(String token) {
        if (token == null) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            return Optional.empty();
        }

        String expectedSignature = signature(parts[0]);
        if (!MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                parts[1].getBytes(StandardCharsets.UTF_8))) {
            return Optional.empty();
        }

        try {
            String payload = new String(
                    base64UrlDecoder.decode(parts[0]), StandardCharsets.UTF_8);
            Matcher userIdMatcher = USER_ID_PATTERN.matcher(payload);
            Matcher roleMatcher = ROLE_PATTERN.matcher(payload);
            Matcher expMatcher = EXP_PATTERN.matcher(payload);

            if (!userIdMatcher.find() || !roleMatcher.find() || !expMatcher.find()) {
                return Optional.empty();
            }

            long userId = Long.parseLong(userIdMatcher.group(1));
            UserRole role = UserRole.valueOf(roleMatcher.group(1));
            long exp = Long.parseLong(expMatcher.group(1));

            if (exp < Instant.now().getEpochSecond()) {
                return Optional.empty();
            }

            return Optional.of(new AuthUseCase.SessionPayload(userId, role, exp));
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }

    private String signature(String encoded) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            byte[] digest = mac.doFinal(encoded.getBytes(StandardCharsets.UTF_8));
            return base64UrlEncoder.encodeToString(digest);
        } catch (Exception exception) {
            throw new IllegalStateException("Gagal membuat tanda tangan token sesi.", exception);
        }
    }
}
