package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuWithDetails;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.ValidationException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.DailyMenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuRepository;

import java.util.List;

public class MenuUseCase {

    public static final String DEFAULT_FALLBACK_PHOTO =
            "/src/assets/images/menu_ayam_bakar_1797083555054.jpg";

    private final MenuRepository menuRepo;
    private final DailyMenuRepository dailyMenuRepo;

    public MenuUseCase(MenuRepository menuRepo, DailyMenuRepository dailyMenuRepo) {
        this.menuRepo = menuRepo;
        this.dailyMenuRepo = dailyMenuRepo;
    }

    public List<MenuEntity> listAllMenus() {
        return menuRepo.findAll();
    }

    public List<DailyMenuWithDetails> listDailyMenus(String tanggal) {
        String targetDate = tanggal == null || tanggal.isBlank()
                ? DomainDateUtils.getTodayWIB()
                : tanggal.trim();
        return dailyMenuRepo.findByDateWithDetails(targetDate);
    }

    public MenuEntity createMenu(
            String namaMenu,
            String deskripsi,
            String kategori,
            Integer harga,
            String foto,
            AvailabilityStatus statusKetersediaan,
            String assignToDate
    ) {
        String cleanNama = trim(namaMenu);
        if (cleanNama.length() < 2) {
            throw new ValidationException("Nama menu wajib diisi minimal 2 karakter.");
        }

        int cleanHarga = validateHarga(harga);
        String cleanFoto = sanitizeMenuPhotoUrl(foto);
        AvailabilityStatus status = statusKetersediaan == AvailabilityStatus.HABIS
                ? AvailabilityStatus.HABIS
                : AvailabilityStatus.TERSEDIA;

        MenuEntity created = menuRepo.save(new MenuEntity(
                0,
                cleanNama,
                trim(deskripsi),
                trim(kategori).isEmpty() ? "Makanan Utama" : trim(kategori),
                cleanHarga,
                cleanFoto,
                status,
                null
        ));

        if (assignToDate != null && !assignToDate.isBlank()) {
            dailyMenuRepo.upsertDailyMenu(created.id(), assignToDate, DailyMenuStatus.AKTIF);
        }

        return created;
    }

    public MenuEntity updateMenu(
            long id,
            String namaMenu,
            String deskripsi,
            String kategori,
            Integer harga,
            String foto,
            AvailabilityStatus statusKetersediaan
    ) {
        MenuEntity existing = menuRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Menu", id));

        String nextNama = existing.namaMenu();
        if (namaMenu != null) {
            String trimmed = namaMenu.trim();
            if (trimmed.length() < 2) {
                throw new ValidationException("Nama menu wajib diisi minimal 2 karakter.");
            }
            nextNama = trimmed;
        }

        String nextDeskripsi = deskripsi != null
                ? deskripsi.trim()
                : existing.deskripsi();

        String nextKategori = existing.kategori();
        if (kategori != null) {
            nextKategori = kategori.trim().isEmpty() ? "Makanan Utama" : kategori.trim();
        }

        int nextHarga = harga != null ? validateHarga(harga) : existing.harga();

        String nextFoto = existing.foto();
        if (foto != null && !foto.trim().isEmpty()) {
            nextFoto = sanitizeMenuPhotoUrl(foto);
        }

        AvailabilityStatus nextStatus = existing.statusKetersediaan();
        if (statusKetersediaan != null) {
            nextStatus = statusKetersediaan == AvailabilityStatus.HABIS
                    ? AvailabilityStatus.HABIS
                    : AvailabilityStatus.TERSEDIA;
        }

        return menuRepo.update(new MenuEntity(
                existing.id(),
                nextNama,
                nextDeskripsi,
                nextKategori,
                nextHarga,
                nextFoto,
                nextStatus,
                existing.createdAt()
        ));
    }

    public void deleteMenu(long id) {
        menuRepo.findById(id).orElseThrow(() -> new EntityNotFoundException("Menu", id));
        menuRepo.delete(id);
    }

    public void setDailyMenuStatus(long menuId, String tanggal, DailyMenuStatus status) {
        menuRepo.findById(menuId).orElseThrow(() -> new EntityNotFoundException("Menu", menuId));
        if (tanggal == null || !tanggal.matches("\\d{4}-\\d{2}-\\d{2}")) {
            throw new ValidationException("Format tanggal harus YYYY-MM-DD.");
        }
        dailyMenuRepo.upsertDailyMenu(menuId, tanggal, status);
    }

    public static String sanitizeMenuPhotoUrl(String raw) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.isEmpty()) {
            return DEFAULT_FALLBACK_PHOTO;
        }
        if (trimmed.startsWith("/src/assets/images/")) {
            return trimmed;
        }
        if (trimmed.matches("^/uploads/[A-Za-z0-9._-]+$")) {
            return trimmed;
        }
        if (trimmed.matches("(?i)^https://.*")) {
            return trimmed;
        }
        if (trimmed.matches("(?i)^data:image/(png|jpeg|jpg|webp);base64,[A-Za-z0-9+/=]+$")) {
            if (trimmed.length() > 3_500_000) {
                throw new ValidationException("Ukuran foto terlalu besar (maksimal 2.5 MB).");
            }
            return trimmed;
        }
        throw new ValidationException(
                "Format foto tidak valid. Gunakan file gambar PNG/JPG/WEBP atau URL HTTPS.");
    }

    private static int validateHarga(Integer harga) {
        int value = harga == null ? 0 : harga;
        if (value < 1_000 || value > 1_000_000) {
            throw new ValidationException(
                    "Harga menu harus antara Rp1.000 hingga Rp1.000.000.");
        }
        return value;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
