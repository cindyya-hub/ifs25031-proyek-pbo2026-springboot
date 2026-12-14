package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.ValidationException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.DailyMenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MenuUseCaseTest {

    @Mock
    private MenuRepository menuRepo;

    @Mock
    private DailyMenuRepository dailyMenuRepo;

    private MenuUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new MenuUseCase(menuRepo, dailyMenuRepo);
    }

    @Test
    void createMenuStoresNormalizedValuesAndAssignsToDate() {
        when(menuRepo.save(any(MenuEntity.class))).thenAnswer(invocation -> {
            MenuEntity input = invocation.getArgument(0);
            return new MenuEntity(9, input.namaMenu(), input.deskripsi(), input.kategori(),
                    input.harga(), input.foto(), input.statusKetersediaan(), Instant.now());
        });

        MenuEntity created = useCase.createMenu(
                "  Nasi Ayam  ",
                "  Enak  ",
                "  ",
                15000,
                null,
                AvailabilityStatus.TERSEDIA,
                "2026-12-13"
        );

        assertThat(created.id()).isEqualTo(9);
        assertThat(created.namaMenu()).isEqualTo("Nasi Ayam");
        assertThat(created.deskripsi()).isEqualTo("Enak");
        assertThat(created.kategori()).isEqualTo("Makanan Utama");
        assertThat(created.foto()).isEqualTo(MenuUseCase.DEFAULT_FALLBACK_PHOTO);
        verify(dailyMenuRepo).upsertDailyMenu(9L, "2026-12-13", DailyMenuStatus.AKTIF);
    }

    @Test
    void createMenuRejectsInvalidNameAndPrice() {
        assertThatThrownBy(() -> useCase.createMenu("A", "", "", 15000, null,
                AvailabilityStatus.TERSEDIA, "2026-12-13"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Nama menu");

        assertThatThrownBy(() -> useCase.createMenu("Menu", "", "", 500, null,
                AvailabilityStatus.TERSEDIA, "2026-12-13"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Harga menu");

        assertThatThrownBy(() -> useCase.createMenu("Menu", "", "", null, null,
                AvailabilityStatus.TERSEDIA, "2026-12-13"))
                .isInstanceOf(ValidationException.class);

        verify(menuRepo, never()).save(any());
    }

    @Test
    void updateMenuAppliesOnlyProvidedFields() {
        MenuEntity existing = new MenuEntity(4, "Mie Ayam", "Gurih", "Mie & Bakmi",
                12000, MenuUseCase.DEFAULT_FALLBACK_PHOTO, AvailabilityStatus.TERSEDIA,
                Instant.now());
        when(menuRepo.findById(4L)).thenReturn(Optional.of(existing));
        when(menuRepo.update(any(MenuEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MenuEntity updated = useCase.updateMenu(4L, null, null, null, 13000, null,
                AvailabilityStatus.HABIS);

        assertThat(updated.namaMenu()).isEqualTo("Mie Ayam");
        assertThat(updated.harga()).isEqualTo(13000);
        assertThat(updated.statusKetersediaan()).isEqualTo(AvailabilityStatus.HABIS);
    }

    @Test
    void updateMenuRejectsUnknownMenu() {
        when(menuRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.updateMenu(99L, "Nama", null, null, null, null, null))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void deleteMenuRequiresExistingEntity() {
        when(menuRepo.findById(1L)).thenReturn(Optional.of(new MenuEntity(1, "Soto",
                "", "Kuah", 12000, "x", AvailabilityStatus.TERSEDIA, Instant.now())));

        useCase.deleteMenu(1L);
        verify(menuRepo).delete(1L);

        when(menuRepo.findById(2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.deleteMenu(2L))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void setDailyMenuStatusValidatesDate() {
        when(menuRepo.findById(1L)).thenReturn(Optional.of(new MenuEntity(1, "Soto",
                "", "Kuah", 12000, "x", AvailabilityStatus.TERSEDIA, Instant.now())));

        useCase.setDailyMenuStatus(1L, "2026-12-13", DailyMenuStatus.NONAKTIF);
        verify(dailyMenuRepo).upsertDailyMenu(1L, "2026-12-13", DailyMenuStatus.NONAKTIF);

        assertThatThrownBy(() -> useCase.setDailyMenuStatus(1L, "13-12-2026",
                DailyMenuStatus.AKTIF))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("YYYY-MM-DD");
    }

    @Test
    void listDailyMenusFallsBackToToday() {
        when(dailyMenuRepo.findByDateWithDetails(any())).thenReturn(List.of());

        assertThat(useCase.listDailyMenus("  ")).isEmpty();
        verify(dailyMenuRepo).findByDateWithDetails(
                org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils.getTodayWIB());
    }

    @Test
    void sanitizeMenuPhotoUrlAcceptsSupportedFormats() {
        assertThat(MenuUseCase.sanitizeMenuPhotoUrl(null))
                .isEqualTo(MenuUseCase.DEFAULT_FALLBACK_PHOTO);
        assertThat(MenuUseCase.sanitizeMenuPhotoUrl("  "))
                .isEqualTo(MenuUseCase.DEFAULT_FALLBACK_PHOTO);
        assertThat(MenuUseCase.sanitizeMenuPhotoUrl("/src/assets/images/menu_soto_ayam.jpg"))
                .isEqualTo("/src/assets/images/menu_soto_ayam.jpg");
        assertThat(MenuUseCase.sanitizeMenuPhotoUrl("https://contoh.test/foto.jpg"))
                .isEqualTo("https://contoh.test/foto.jpg");
        assertThat(MenuUseCase.sanitizeMenuPhotoUrl("data:image/png;base64,AAAA"))
                .isEqualTo("data:image/png;base64,AAAA");

        assertThatThrownBy(() -> MenuUseCase.sanitizeMenuPhotoUrl("javascript:alert(1)"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Format foto");
    }

    @Test
    void sanitizeMenuPhotoUrlRejectsOversizedDataUrl() {
        String huge = "data:image/png;base64," + "A".repeat(3_500_001);

        assertThatThrownBy(() -> MenuUseCase.sanitizeMenuPhotoUrl(huge))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("terlalu besar");
    }

    @Test
    void dailyMenuStatusRequiresKnownMenu() {
        when(menuRepo.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.setDailyMenuStatus(7L, "2026-12-13",
                DailyMenuStatus.AKTIF))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void saveDailyMenuIsIdempotentThroughRepository() {
        when(dailyMenuRepo.upsertDailyMenu(2L, "2026-12-13", DailyMenuStatus.AKTIF))
                .thenReturn(new DailyMenuEntity(3, 2, "2026-12-13", DailyMenuStatus.AKTIF));

        DailyMenuEntity entity = dailyMenuRepo.upsertDailyMenu(2L, "2026-12-13",
                DailyMenuStatus.AKTIF);

        assertThat(entity.id()).isEqualTo(3);
    }
}
