package org.delcom.ifs25031springbootkantincheck.adapter.storage;

import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Menyimpan path foto profil per user pada tabel {@code system_settings}.
 *
 * <p>Dipakai agar fitur "Profil: nama, password, foto" pada modul dapat
 * berjalan tanpa mengubah skema tabel {@code users} yang sudah stabil dan
 * dipakai bersama repository JDBC maupun API lama.</p>
 */
@Component
public class UserPhotoStore {

    private static final String KEY_PREFIX = "user_photo.";

    private final SystemSettingsRepository settingsRepository;

    public UserPhotoStore(SystemSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    public Optional<String> find(long userId) {
        String value = settingsRepository.getAll().get(KEY_PREFIX + userId);
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(value.trim());
    }

    public void save(long userId, String path) {
        settingsRepository.setMany(Map.of(KEY_PREFIX + userId, path == null ? "" : path));
    }

    public void remove(long userId) {
        save(userId, "");
    }
}
