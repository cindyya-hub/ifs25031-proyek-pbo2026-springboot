import type {
  DailyTrendItem,
  DashboardSummary,
  MenuDistributionItem,
} from '../domain/entities.ts';
import type {
  IDailyMenuRepository,
  IMenuSelectionRepository,
  IStudentRepository,
} from '../domain/repositories.ts';
import { getShortDayNameId, getTodayWIB, shiftDate } from '../domain/dateUtils.ts';
import type { SelectionUseCase } from './SelectionUseCase.ts';

const CHART_COLORS = [
  '#10B981', // emerald
  '#3B82F6', // blue
  '#F59E0B', // amber
  '#8B5CF6', // violet
  '#EC4899', // pink
  '#14B8A6', // teal
];

export class DashboardStatsUseCase {
  constructor(
    private readonly dailyMenuRepo: IDailyMenuRepository,
    private readonly selectionRepo: IMenuSelectionRepository,
    private readonly studentRepo: IStudentRepository,
    private readonly selectionUseCase: SelectionUseCase,
  ) {}

  async getDashboardSummary(tanggal?: string): Promise<DashboardSummary> {
    const today = tanggal?.trim() || getTodayWIB();
    const yesterday = shiftDate(today, -1);
    const weekStart = shiftDate(today, -6);

    const [
      todayMenus,
      todaySelections,
      yesterdayCount,
      totalMahasiswa,
      period,
      rangeCounts,
    ] = await Promise.all([
      this.dailyMenuRepo.findByDateWithDetails(today),
      this.selectionRepo.findDetailsByDate(today),
      this.selectionRepo.countByDate(yesterday),
      this.studentRepo.countAll(),
      this.selectionUseCase.getOrInitPeriod(today),
      this.selectionRepo.getDailyCountsInRange(weekStart, today),
    ]);

    const activeMenus = todayMenus.filter(
      (m) => m.dailyStatus === 'AKTIF' && m.statusKetersediaan === 'TERSEDIA',
    );
    const pilihanHariIni = todaySelections.length;
    const belumMemilih = Math.max(0, totalMahasiswa - pilihanHariIni);
    const yesterdayUnselected = Math.max(0, totalMahasiswa - yesterdayCount);

    const pilihanDeltaPercent =
      yesterdayCount > 0
        ? Math.round(((pilihanHariIni - yesterdayCount) / yesterdayCount) * 100)
        : pilihanHariIni > 0
          ? 100
          : 0;

    const belumMemilihDeltaPercent =
      yesterdayUnselected > 0
        ? Math.round(((belumMemilih - yesterdayUnselected) / yesterdayUnselected) * 100)
        : 0;

    // Distribution for Donut Chart
    const countsByMenu = new Map<number, { menuId: number; namaMenu: string; count: number }>();
    for (const sel of todaySelections) {
      const existing = countsByMenu.get(sel.menuId);
      if (existing) {
        existing.count += 1;
      } else {
        countsByMenu.set(sel.menuId, {
          menuId: sel.menuId,
          namaMenu: sel.namaMenu,
          count: 1,
        });
      }
    }

    const sortedMenus = Array.from(countsByMenu.values()).sort((a, b) => b.count - a.count);
    const totalChoices = sortedMenus.reduce((sum, item) => sum + item.count, 0);

    const distribution: MenuDistributionItem[] = sortedMenus.map((item, idx) => ({
      menuId: item.menuId,
      namaMenu: item.namaMenu,
      count: item.count,
      percentage:
        totalChoices > 0 ? Number(((item.count / totalChoices) * 100).toFixed(1)) : 0,
      color: CHART_COLORS[idx % CHART_COLORS.length],
    }));

    const topMenu = sortedMenus[0];

    // 7-day trend
    const weeklyTrend: DailyTrendItem[] = [];
    for (let i = -6; i <= 0; i++) {
      const dateKey = shiftDate(today, i);
      const dayItems = rangeCounts.filter((r) => r.tanggal === dateKey);
      const totalDayCount = dayItems.reduce((sum, r) => sum + r.count, 0);
      const dayTop = dayItems.slice().sort((a, b) => b.count - a.count)[0];
      const prevCount = weeklyTrend.length > 0 ? weeklyTrend[weeklyTrend.length - 1].count : 0;

      weeklyTrend.push({
        tanggal: dateKey,
        hari: getShortDayNameId(dateKey),
        count: totalDayCount,
        topMenu: dayTop ? dayTop.namaMenu : '-',
        deltaFromPrev: weeklyTrend.length > 0 ? totalDayCount - prevCount : 0,
      });
    }

    return {
      tanggal: today,
      stats: {
        menuAktif: activeMenus.length,
        pilihanHariIni,
        pilihanDeltaPercent,
        belumMemilih,
        belumMemilihDeltaPercent,
        totalMahasiswa,
        menuTerpopuler: topMenu ? topMenu.namaMenu : 'Belum Ada',
        menuTerpopulerCount: topMenu ? topMenu.count : 0,
      },
      period,
      todayMenus,
      distribution,
      recentSelections: todaySelections.slice(0, 8),
      weeklyTrend,
    };
  }
}
