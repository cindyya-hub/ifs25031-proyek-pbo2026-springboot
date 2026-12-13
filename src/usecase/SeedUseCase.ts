import type {
  IDailyMenuRepository,
  IMenuRepository,
  IMenuSelectionRepository,
  ISelectionPeriodRepository,
  IStudentRepository,
  ISystemSettingsRepository,
  IUserRepository,
} from '../domain/repositories.ts';
import { getTodayWIB, shiftDate } from '../domain/dateUtils.ts';
import type { IPasswordHasher } from './AuthUseCase.ts';

const SAMPLE_MENUS = [
  {
    namaMenu: 'Nasi Ayam Bakar',
    deskripsi: 'Ayam bakar bumbu kecap manis asap dengan nasi hangat, lalapan segar, dan sambal terasi.',
    kategori: 'Makanan Utama',
    harga: 15000,
    foto: '/src/assets/images/menu_ayam_bakar_1797083555054.jpg',
    statusKetersediaan: 'TERSEDIA' as const,
  },
  {
    namaMenu: 'Nasi Goreng Spesial',
    deskripsi: 'Nasi goreng rempah gurih dengan telur mata sapi, kerupuk renyah, dan acar segar.',
    kategori: 'Makanan Utama',
    harga: 13000,
    foto: '/src/assets/images/menu_nasi_goreng_1797083555929.jpg',
    statusKetersediaan: 'TERSEDIA' as const,
  },
  {
    namaMenu: 'Soto Ayam',
    deskripsi: 'Soto kuah kuning hangat dengan suwiran ayam kampung, telur rebus, bihun, dan seledri.',
    kategori: 'Kuah & Hangat',
    harga: 12000,
    foto: '/src/assets/images/menu_soto_ayam_1797083556153.jpg',
    statusKetersediaan: 'TERSEDIA' as const,
  },
  {
    namaMenu: 'Mie Ayam',
    deskripsi: 'Mie kenyal dengan topping ayam kecap jamur, sawi hijau rebus, dan pangsit goreng.',
    kategori: 'Mie & Bakmi',
    harga: 12000,
    foto: '/src/assets/images/menu_mie_ayam_1797083555092.jpg',
    statusKetersediaan: 'TERSEDIA' as const,
  },
  {
    namaMenu: 'Nasi Rendang Sapi',
    deskripsi: 'Daging sapi empuk bumbu rendang Minang otentik dengan daun singkong dan sambal ijo.',
    kategori: 'Menu Spesial',
    harga: 18000,
    foto: '/src/assets/images/menu_rendang_sapi_1797083556587.jpg',
    statusKetersediaan: 'TERSEDIA' as const,
  },
];

const SAMPLE_STUDENTS = [
  { nim: '11S23001', nama: 'Budi Santoso', prodi: 'Informatika' },
  { nim: '11S23002', nama: 'Citra Angelina', prodi: 'Sistem Informasi' },
  { nim: '11S23003', nama: 'Daniel Pratama', prodi: 'Informatika' },
  { nim: '11S23004', nama: 'Eka Putri', prodi: 'Teknik Elektro' },
  { nim: '11S23005', nama: 'Fahri Ramadhan', prodi: 'Manajemen Rekayasa' },
  { nim: '11S23006', nama: 'Grace Hutabarat', prodi: 'Informatika' },
  { nim: '11S23007', nama: 'Hendra Simanjuntak', prodi: 'Teknologi Informasi' },
  { nim: '11S23008', nama: 'Indah Tambunan', prodi: 'Sistem Informasi' },
  { nim: '11S23009', nama: 'Joshua Siregar', prodi: 'Informatika' },
  { nim: '11S23010', nama: 'Kevin Pasaribu', prodi: 'Teknik Bioproses' },
  { nim: '11S23011', nama: 'Lestari Sitorus', prodi: 'Sistem Informasi' },
  { nim: '11S23012', nama: 'Michael Nababan', prodi: 'Informatika' },
];

export class SeedUseCase {
  private seedPromise: Promise<void> | null = null;
  private seededDone = false;

  constructor(
    private readonly menuRepo: IMenuRepository,
    private readonly dailyMenuRepo: IDailyMenuRepository,
    private readonly userRepo: IUserRepository,
    private readonly studentRepo: IStudentRepository,
    private readonly selectionRepo: IMenuSelectionRepository,
    private readonly periodRepo: ISelectionPeriodRepository,
    private readonly settingsRepo: ISystemSettingsRepository,
    private readonly passwordHasher: IPasswordHasher,
    private readonly adminPasscodeProvider: () => string | undefined,
  ) {}

  async ensureSeeded(): Promise<void> {
    if (this.seededDone) return;
    if (this.seedPromise) return this.seedPromise;

    this.seedPromise = this.runSeed().finally(() => {
      this.seedPromise = null;
    });
    return this.seedPromise;
  }

  private async runSeed(): Promise<void> {
    const adminCount = await this.userRepo.countByRole('ADMIN');
    if (adminCount === 0) {
      const initialPassword =
        (this.adminPasscodeProvider() ?? '').trim() || 'admin123';
      const passwordHash = await this.passwordHasher.hash(initialPassword);
      const existingAdmin = await this.userRepo.findByEmailOrUsername('admin');
      if (existingAdmin) {
        await this.userRepo.update(existingAdmin.id, {
          role: 'ADMIN',
          passwordHash,
        });
      } else {
        await this.userRepo.save({
          uid: null,
          nama: 'Admin Kantin',
          username: 'admin',
          email: 'admin@itdel.ac.id',
          passwordHash,
          role: 'ADMIN',
        });
      }
    }

    const existingMenus = await this.menuRepo.findAll();
    if (existingMenus.length > 0) {
      this.seededDone = true;
      return;
    }

    await this.settingsRepo.setMany({
      campus_name: 'Institut Teknologi Del',
      default_waktu_mulai: '06:00',
      default_waktu_selesai: '22:00',
      canteen_slogan: 'Kantin lebih teratur, kampus lebih nyaman',
    });

    const createdMenus = [];
    for (const m of SAMPLE_MENUS) {
      createdMenus.push(await this.menuRepo.save(m));
    }

    const createdStudents = [];
    for (const s of SAMPLE_STUDENTS) {
      const slug = s.nim.toLowerCase();
      const existingUser = await this.userRepo.findByEmailOrUsername(slug);
      const user =
        existingUser ??
        (await this.userRepo.save({
          uid: null,
          nama: s.nama,
          username: slug,
          email: `${slug}@students.del.ac.id`,
          passwordHash: null,
          role: 'STUDENT',
        }));

      const existingStudent = await this.studentRepo.findByUserId(user.id);
      const student =
        existingStudent ??
        (await this.studentRepo.save({
          userId: user.id,
          nim: s.nim,
          nama: s.nama,
          prodi: s.prodi,
        }));
      createdStudents.push(student);
    }

    const today = getTodayWIB();
    await this.periodRepo.upsertPeriod({
      tanggal: today,
      waktuMulai: '06:00',
      waktuSelesai: '22:00',
      status: 'OPEN',
    });

    // Seed 7 days of daily menus and realistic student selections
    const dailyDistributionPattern: number[][] = [
      [0, 0, 1, 2, 0, 1, 3, 2, 4], // today -6
      [0, 1, 1, 0, 2, 3, 0, 4, 1, 2], // today -5
      [1, 0, 2, 2, 0, 3, 1, 4], // today -4
      [0, 0, 1, 2, 0, 1, 3, 4, 0, 2, 1], // today -3
      [0, 1, 2, 0, 1, 3, 0, 2, 4, 1], // today -2
      [0, 1, 2, 0, 3, 1, 0, 2], // yesterday
      [0, 1, 2, 0, 1, 0, 2, 3, 0], // today (9 out of 12 selected -> 3 belum memilih)
    ];

    for (let dayOffset = -6; dayOffset <= 0; dayOffset++) {
      const dateStr = shiftDate(today, dayOffset);
      const dailyMenusForDate = [];
      for (const menu of createdMenus) {
        const dm = await this.dailyMenuRepo.upsertDailyMenu(menu.id, dateStr, 'AKTIF');
        dailyMenusForDate.push(dm);
      }

      const pattern = dailyDistributionPattern[dayOffset + 6];
      for (let idx = 0; idx < pattern.length && idx < createdStudents.length; idx++) {
        const menuIdx = pattern[idx] % dailyMenusForDate.length;
        await this.selectionRepo.upsertSelection({
          studentId: createdStudents[idx].id,
          dailyMenuId: dailyMenusForDate[menuIdx].id,
          tanggal: dateStr,
        });
      }
    }

    this.seededDone = true;
  }
}
