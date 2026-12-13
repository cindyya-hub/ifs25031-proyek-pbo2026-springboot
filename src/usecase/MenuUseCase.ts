import type {
  AvailabilityStatus,
  DailyMenuStatus,
  DailyMenuWithDetails,
  MenuEntity,
} from '../domain/entities.ts';
import { EntityNotFoundException, ValidationException } from '../domain/exceptions.ts';
import type { IDailyMenuRepository, IMenuRepository } from '../domain/repositories.ts';
import { getTodayWIB } from '../domain/dateUtils.ts';

const DEFAULT_FALLBACK_PHOTO = '/src/assets/images/menu_ayam_bakar_1797083555054.jpg';

export function sanitizeMenuPhotoUrl(raw?: string): string {
  const trimmed = (raw ?? '').trim();
  if (!trimmed) return DEFAULT_FALLBACK_PHOTO;

  if (trimmed.startsWith('/src/assets/images/')) {
    return trimmed;
  }
  if (/^https:\/\//i.test(trimmed)) {
    return trimmed;
  }
  if (/^data:image\/(png|jpeg|jpg|webp);base64,[A-Za-z0-9+/=]+$/i.test(trimmed)) {
    if (trimmed.length > 3_500_000) {
      throw new ValidationException('Ukuran foto terlalu besar (maksimal 2.5 MB).');
    }
    return trimmed;
  }
  throw new ValidationException(
    'Format foto tidak valid. Gunakan file gambar PNG/JPG/WEBP atau URL HTTPS.',
  );
}

export class MenuUseCase {
  constructor(
    private readonly menuRepo: IMenuRepository,
    private readonly dailyMenuRepo: IDailyMenuRepository,
  ) {}

  async listAllMenus(): Promise<MenuEntity[]> {
    return this.menuRepo.findAll();
  }

  async listDailyMenus(tanggal?: string): Promise<DailyMenuWithDetails[]> {
    const targetDate = tanggal?.trim() || getTodayWIB();
    return this.dailyMenuRepo.findByDateWithDetails(targetDate);
  }

  async createMenu(input: {
    namaMenu: string;
    deskripsi?: string;
    kategori?: string;
    harga: number;
    foto?: string;
    statusKetersediaan?: AvailabilityStatus;
    assignToDate?: string;
  }): Promise<MenuEntity> {
    const namaMenu = input.namaMenu.trim();
    if (!namaMenu || namaMenu.length < 2) {
      throw new ValidationException('Nama menu wajib diisi minimal 2 karakter.');
    }
    const harga = Number(input.harga);
    if (!Number.isFinite(harga) || harga < 1000 || harga > 1_000_000) {
      throw new ValidationException('Harga menu harus antara Rp1.000 hingga Rp1.000.000.');
    }
    const foto = sanitizeMenuPhotoUrl(input.foto);
    const statusKetersediaan: AvailabilityStatus =
      input.statusKetersediaan === 'HABIS' ? 'HABIS' : 'TERSEDIA';

    const created = await this.menuRepo.save({
      namaMenu,
      deskripsi: (input.deskripsi ?? '').trim(),
      kategori: (input.kategori ?? 'Makanan Utama').trim() || 'Makanan Utama',
      harga: Math.round(harga),
      foto,
      statusKetersediaan,
    });

    if (input.assignToDate) {
      await this.dailyMenuRepo.upsertDailyMenu(created.id, input.assignToDate, 'AKTIF');
    }

    return created;
  }

  async updateMenu(
    id: number,
    input: {
      namaMenu?: string;
      deskripsi?: string;
      kategori?: string;
      harga?: number;
      foto?: string;
      statusKetersediaan?: AvailabilityStatus;
    },
  ): Promise<MenuEntity> {
    const existing = await this.menuRepo.findById(id);
    if (!existing) {
      throw new EntityNotFoundException('Menu', id);
    }

    const patch: Partial<MenuEntity> = {};
    if (input.namaMenu !== undefined) {
      const trimmed = input.namaMenu.trim();
      if (trimmed.length < 2) {
        throw new ValidationException('Nama menu wajib diisi minimal 2 karakter.');
      }
      patch.namaMenu = trimmed;
    }
    if (input.deskripsi !== undefined) {
      patch.deskripsi = input.deskripsi.trim();
    }
    if (input.kategori !== undefined) {
      patch.kategori = input.kategori.trim() || 'Makanan Utama';
    }
    if (input.harga !== undefined) {
      const harga = Number(input.harga);
      if (!Number.isFinite(harga) || harga < 1000 || harga > 1_000_000) {
        throw new ValidationException('Harga menu harus antara Rp1.000 hingga Rp1.000.000.');
      }
      patch.harga = Math.round(harga);
    }
    if (input.foto !== undefined && input.foto.trim() !== '') {
      patch.foto = sanitizeMenuPhotoUrl(input.foto);
    }
    if (input.statusKetersediaan !== undefined) {
      patch.statusKetersediaan =
        input.statusKetersediaan === 'HABIS' ? 'HABIS' : 'TERSEDIA';
    }

    return this.menuRepo.update(id, patch);
  }

  async deleteMenu(id: number): Promise<void> {
    const existing = await this.menuRepo.findById(id);
    if (!existing) {
      throw new EntityNotFoundException('Menu', id);
    }
    await this.menuRepo.delete(id);
  }

  async setDailyMenuStatus(input: {
    menuId: number;
    tanggal: string;
    status: DailyMenuStatus;
  }): Promise<void> {
    const menu = await this.menuRepo.findById(input.menuId);
    if (!menu) {
      throw new EntityNotFoundException('Menu', input.menuId);
    }
    if (!/^\d{4}-\d{2}-\d{2}$/.test(input.tanggal)) {
      throw new ValidationException('Format tanggal harus YYYY-MM-DD.');
    }
    await this.dailyMenuRepo.upsertDailyMenu(input.menuId, input.tanggal, input.status);
  }
}
