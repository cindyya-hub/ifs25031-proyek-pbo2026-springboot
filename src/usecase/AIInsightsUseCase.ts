import type {
  AIAnalysisInput,
  AIAnalysisResult,
  DailyTrendItem,
} from '../domain/entities.ts';
import type {
  IAIAnalyzerPort,
  IDailyMenuRepository,
  IMenuRepository,
  IMenuSelectionRepository,
  IStudentRepository,
} from '../domain/repositories.ts';
import { getShortDayNameId, getTodayWIB, shiftDate } from '../domain/dateUtils.ts';

export class AIInsightsUseCase {
  constructor(
    private readonly menuRepo: IMenuRepository,
    private readonly dailyMenuRepo: IDailyMenuRepository,
    private readonly selectionRepo: IMenuSelectionRepository,
    private readonly studentRepo: IStudentRepository,
    private readonly aiAnalyzer: IAIAnalyzerPort,
  ) {}

  async generateInsights(): Promise<AIAnalysisResult> {
    const today = getTodayWIB();
    const weekStart = shiftDate(today, -6);

    const [allMenus, todayMenus, totalStudents, rangeCounts] = await Promise.all([
      this.menuRepo.findAll(),
      this.dailyMenuRepo.findByDateWithDetails(today),
      this.studentRepo.countAll(),
      this.selectionRepo.getDailyCountsInRange(weekStart, today),
    ]);

    const todayCountByMenu = new Map<number, number>();
    let todaySelections = 0;
    for (const dm of todayMenus) {
      todayCountByMenu.set(dm.menuId, dm.selectionCount);
      todaySelections += dm.selectionCount;
    }

    const sevenDayCountByMenu = new Map<number, number>();
    for (const rc of rangeCounts) {
      sevenDayCountByMenu.set(
        rc.menuId,
        (sevenDayCountByMenu.get(rc.menuId) ?? 0) + rc.count,
      );
    }

    const weeklyTrend: DailyTrendItem[] = [];
    for (let i = -6; i <= 0; i++) {
      const dateKey = shiftDate(today, i);
      const dayRows = rangeCounts.filter((r) => r.tanggal === dateKey);
      const count = dayRows.reduce((sum, r) => sum + r.count, 0);
      const top = dayRows.slice().sort((a, b) => b.count - a.count)[0];
      const prevCount: number =
        weeklyTrend.length > 0 ? weeklyTrend[weeklyTrend.length - 1].count : 0;
      weeklyTrend.push({
        tanggal: dateKey,
        hari: getShortDayNameId(dateKey),
        count,
        topMenu: top ? top.namaMenu : '-',
        deltaFromPrev: weeklyTrend.length > 0 ? count - prevCount : 0,
      });
    }

    const input: AIAnalysisInput = {
      tanggal: today,
      totalStudents,
      todaySelections,
      menus: allMenus.map((m) => ({
        namaMenu: m.namaMenu,
        kategori: m.kategori,
        harga: m.harga,
        statusKetersediaan: m.statusKetersediaan,
        todayCount: todayCountByMenu.get(m.id) ?? 0,
        sevenDayCount: sevenDayCountByMenu.get(m.id) ?? 0,
      })),
      weeklyTrend,
    };

    return this.aiAnalyzer.analyzeMenuTrends(input);
  }
}
