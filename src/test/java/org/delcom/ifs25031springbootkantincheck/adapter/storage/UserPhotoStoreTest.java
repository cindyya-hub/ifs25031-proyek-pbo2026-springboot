package org.delcom.ifs25031springbootkantincheck.adapter.storage;

import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserPhotoStoreTest {

    @Mock
    private SystemSettingsRepository settings;

    @Test
    void findReturnsTrimmedPathOrEmpty() {
        when(settings.getAll()).thenReturn(Map.of(
                "user_photo.1", "  /uploads/a.png  ",
                "user_photo.2", "   "));
        UserPhotoStore store = new UserPhotoStore(settings);

        assertThat(store.find(1)).contains("/uploads/a.png");
        assertThat(store.find(2)).isEmpty();
        assertThat(store.find(3)).isEmpty();
    }

    @Test
    void saveAndRemoveWriteToSettings() {
        UserPhotoStore store = new UserPhotoStore(settings);

        store.save(7, "/uploads/x.png");
        store.save(8, null);
        store.remove(9);

        verify(settings).setMany(Map.of("user_photo.7", "/uploads/x.png"));
        verify(settings).setMany(Map.of("user_photo.8", ""));
        verify(settings).setMany(Map.of("user_photo.9", ""));
    }
}
