import type {
  MenuSelectionEntity,
  PeriodStatus,
  SelectionPeriodEntity,
  SelectionRecordDetail,
} from '../domain/entities.ts';
import {
  EntityNotFoundException,
  ForbiddenException,
  ValidationException,
} from '../domain/exceptions.ts';
import type {
  IDailyMenuRepository,
  IMenuRepository,
  IMenuSelectionRepository,
  ISelectionPeriodRepository,
  IStudentRepository,
  ISystemSettingsRepository,
} from '../domain/repositories.ts';
import { getCurrentTimeWIB, getTodayWIB } from '../domain/dateUtils.ts';

export class SelectionUseCase {
  constructor(
    private readonly selectionRepo: IMenuSelectionRepository,
    private readonly dailyMenuRepo: IDailyMenuRepository,
    private readonly menuRepo: IMenuRepository,
    private readonly studentRepo: IStudentRepository,
    private readonly periodRepo: ISelectionPeriodRepository,
    private readonly settingsRepo: ISystemSettingsRepository,
  ) {}

  async getOrInitPeriod(tanggal?: string): Promise<SelectionPeriodEntity> {
    const targetDate = tanggal?.trim() || getTodayWIB();
    const existing = await this.periodRepo.findByDate(targetDate);
    if (existing) return existing;

    const settings = await this.settingsRepo.getAll();
    const defaultStart = settings['default_waktu_mulai'] || '06:00';
    const defaultEnd = settings['default_waktu_selesai'] || '22:00';
    return this.periodRepo.upsertPeriod({
      tanggal: targetDate,
      waktuMulai: defaultStart,
      waktuSelesai: defaultEnd,
      status: 'OPEN',
    });
  }

  async updatePeriod(input: {
    tanggal: string;
    waktuMulai: string;
    waktuSelesai: string;
    status: PeriodStatus;
  }): Promise<SelectionPeriodEntity> {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(input.tanggal)) {
      throw new ValidationException('Format tanggal tidak valid.');
    }
    if (!/^\d{2}:\d{2}$/.test(input.waktuMulai) || !/^\d{2}:\d{2}$/.test(input.waktuSelesai)) {
      throw new ValidationException('Format jam harus HH:MM.');
    }
    if (input.waktuMulai >= input.waktuSelesai) {
      throw new ValidationException('Waktu selesai harus lebih besar dari waktu mulai.');
    }
    return this.periodRepo.upsertPeriod(input);
  }

  async selectMenuForStudent(input: {
    studentId: number;
    dailyMenuId: number;
    tanggal?: string;
  }): Promise<MenuSelectionEntity> {
    const tanggal = input.tanggal?.trim() || getTodayWIB();
    const today = getTodayWIB();
    if (tanggal !== today) {
      throw new ValidationException('Pemilihan menu hanya dapat dilakukan untuk hari ini.');
    }

    const student = await this.studentRepo.findById(input.studentId);
    if (!student) {
      throw new EntityNotFoundException('Mahasiswa', input.studentId);
    }

    const period = await this.getOrInitPeriod(tanggal);
    if (period.status !== 'OPEN') {
      throw new ForbiddenException(
        'Periode pemilihan menu hari ini telah ditutup oleh Admin.',
      );
    }

    const nowTime = getCurrentTimeWIB();
    if (nowTime < period.waktuMulai || nowTime > period.waktuSelesai) {
      throw new ForbiddenException(
        `Pemilihan menu hanya dibuka pukul ${period.waktuMulai} – ${period.waktuSelesai} WIB.`,
      );
    }

    const dailyMenu = await this.dailyMenuRepo.findById(input.dailyMenuId);
    if (!dailyMenu || dailyMenu.tanggal !== tanggal) {
      throw new EntityNotFoundException('Menu Harian', input.dailyMenuId);
    }
    if (dailyMenu.status !== 'AKTIF') {
      throw new ValidationException('Menu ini tidak aktif pada jadwal hari ini.');
    }

    const menu = await this.menuRepo.findById(dailyMenu.menuId);
    if (!menu) {
      throw new EntityNotFoundException('Menu', dailyMenu.menuId);
    }
    if (menu.statusKetersediaan !== 'TERSEDIA') {
      throw new ValidationException(`Maaf, menu "${menu.namaMenu}" sedang tidak tersedia (Habis).`);
    }

    return this.selectionRepo.upsertSelection({
      studentId: student.id,
      dailyMenuId: dailyMenu.id,
      tanggal,
    });
  }

  async getStudentTodayAndHistory(studentId: number): Promise<{
    today: string;
    period: SelectionPeriodEntity;
    todaySelection: SelectionRecordDetail | null;
    history: SelectionRecordDetail[];
  }> {
    const today = getTodayWIB();
    const period = await this.getOrInitPeriod(today);
    const history = await this.selectionRepo.findDetailsByStudent(studentId);
    const todaySelection = history.find((item) => item.tanggal === today) ?? null;

    return {
      today,
      period,
      todaySelection,
      history,
    };
  }

  async getAdminSelectionsOverview(params: {
    tanggal?: string;
    search?: string;
  }): Promise<{
    tanggal: string;
    period: SelectionPeriodEntity;
    selected: SelectionRecordDetail[];
    unselectedStudents: Array<{ id: number; nim: string; nama: string; prodi: string }>;
  }> {
    const tanggal = params.tanggal?.trim() || getTodayWIB();
    const period = await this.getOrInitPeriod(tanggal);
    const allSelected = await this.selectionRepo.findDetailsByDate(tanggal);
    const allStudents = await this.studentRepo.findAll();

    const selectedIds = new Set(allSelected.map((s) => s.studentId));
    const q = (params.search ?? '').trim().toLowerCase();

    const selected = q
      ? allSelected.filter(
          (s) =>
            s.studentName.toLowerCase().includes(q) ||
            s.nim.toLowerCase().includes(q) ||
            s.namaMenu.toLowerCase().includes(q),
        )
      : allSelected;

    const unselectedStudents = allStudents
      .filter((st) => !selectedIds.has(st.id))
      .filter((st) =>
        q ? st.nama.toLowerCase().includes(q) || st.nim.toLowerCase().includes(q) : true,
      )
      .map((st) => ({
        id: st.id,
        nim: st.nim,
        nama: st.nama,
        prodi: st.prodi,
      }));

    return {
      tanggal,
      period,
      selected,
      unselectedStudents,
    };
  }

  async getHistory(params: {
    startDate?: string;
    endDate?: string;
    menuId?: number;
    search?: string;
  }): Promise<SelectionRecordDetail[]> {
    return this.selectionRepo.findDetailsRange(params);
  }
}
