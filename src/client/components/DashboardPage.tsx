import React, { useMemo, useState } from 'react';
import {
  AlertCircle,
  ArrowRight,
  BarChart3,
  CheckCircle2,
  ClipboardCheck,
  Edit3,
  FileBarChart2,
  Flame,
  History,
  PieChart,
  Plus,
  Search,
  Settings,
  Star,
  Trash2,
  TrendingDown,
  TrendingUp,
  Users,
  Utensils,
  XCircle,
} from 'lucide-react';
import { formatRupiah, formatTimeWib } from '../api.ts';
import type { DailyMenuWithDetails, DashboardSummary, MenuItem } from '../types.ts';
import { FoodImage } from './FoodImage.tsx';

export type AdminRoute =
  | 'dashboard'
  | 'menu-harian'
  | 'pilihan-menu'
  | 'riwayat'
  | 'analisis-ai'
  | 'pengaturan';

interface DashboardPageProps {
  adminName: string;
  summary: DashboardSummary | null;
  loading: boolean;
  onNavigate: (route: AdminRoute) => void;
  onOpenAddMenu: () => void;
  onOpenEditMenu: (menu: Partial<MenuItem>) => void;
  onDeleteMenu: (menuId: number, menuName: string) => void;
}

export const DashboardPage: React.FC<DashboardPageProps> = ({
  adminName,
  summary,
  loading,
  onNavigate,
  onOpenAddMenu,
  onOpenEditMenu,
  onDeleteMenu,
}) => {
  const [historySearch, setHistorySearch] = useState('');
  const [historyMenuFilter, setHistoryMenuFilter] = useState<string>('ALL');
  const [hoveredSlice, setHoveredSlice] = useState<number | null>(null);
  const [hoveredBarIdx, setHoveredBarIdx] = useState<number | null>(null);

  const totalDistribution = useMemo(
    () => summary?.distribution.reduce((sum, item) => sum + item.count, 0) ?? 0,
    [summary],
  );

  const filteredRecentSelections = useMemo(() => {
    const list = summary?.recentSelections ?? [];
    const q = historySearch.trim().toLowerCase();
    return list.filter((item) => {
      const matchMenu =
        historyMenuFilter === 'ALL' || String(item.menuId) === historyMenuFilter;
      const matchQuery =
        !q ||
        item.studentName.toLowerCase().includes(q) ||
        item.nim.toLowerCase().includes(q) ||
        item.namaMenu.toLowerCase().includes(q);
      return matchMenu && matchQuery;
    });
  }, [summary, historySearch, historyMenuFilter]);

  const maxTrendCount = useMemo(() => {
    const counts = summary?.weeklyTrend.map((d) => d.count) ?? [0];
    return Math.max(10, ...counts);
  }, [summary]);

  // SVG Donut math
  const donutSegments = useMemo(() => {
    const items = summary?.distribution ?? [];
    const total = items.reduce((s, i) => s + i.count, 0);
    if (total === 0) return [];
    const radius = 56;
    const circumference = 2 * Math.PI * radius;
    let accumulated = 0;

    return items.map((item, idx) => {
      const fraction = item.count / total;
      const dashLength = fraction * circumference;
      const dashOffset = -accumulated * circumference;
      accumulated += fraction;
      return {
        ...item,
        idx,
        radius,
        circumference,
        dashLength,
        dashOffset,
      };
    });
  }, [summary]);

  if (loading && !summary) {
    return (
      <div className="space-y-6 animate-pulse">
        <div className="h-28 rounded-2xl bg-emerald-100/60" />
        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-28 rounded-2xl bg-white border border-slate-200/70" />
          ))}
        </div>
        <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
          <div className="xl:col-span-7 h-72 rounded-2xl bg-white border border-slate-200/70" />
          <div className="xl:col-span-5 h-72 rounded-2xl bg-white border border-slate-200/70" />
        </div>
      </div>
    );
  }

  const stats = summary?.stats;
  const todayMenus = summary?.todayMenus ?? [];

  const handleEditCard = (dm: DailyMenuWithDetails) => {
    onOpenEditMenu({
      id: dm.menuId,
      namaMenu: dm.namaMenu,
      deskripsi: dm.deskripsi,
      kategori: dm.kategori,
      harga: dm.harga,
      foto: dm.foto,
      statusKetersediaan: dm.statusKetersediaan,
    });
  };

  return (
    <div className="space-y-6">
      {/* Welcome Hero Banner */}
      <section className="relative rounded-2xl overflow-hidden bg-gradient-to-r from-[#E6F7EE] via-[#ECFDF5] to-[#D1FAE5] border border-emerald-200/70 px-6 py-6 sm:px-8">
        <img
          src="/src/assets/images/campus_hero_banner_1797083557168.jpg"
          alt="Ilustrasi Kampus Institut Teknologi Del"
          referrerPolicy="no-referrer"
          className="hidden md:block absolute right-0 top-0 h-full w-1/2 object-cover opacity-30 pointer-events-none [mask-image:linear-gradient(to_left,black_30%,transparent)]"
        />
        <div className="relative z-10 max-w-2xl">
          <h1 className="font-display text-2xl sm:text-3xl font-bold text-slate-900 tracking-tight [text-wrap:balance]">
            Selamat datang, {adminName.split(' ')[0]} 👋
          </h1>
          <p className="mt-1.5 text-sm sm:text-base text-slate-600">
            Pantau menu dan pilihan mahasiswa hari ini.
          </p>
        </div>
      </section>

      {/* 4 KPI Stat Cards */}
      <section className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        {/* Card 1: Menu Aktif */}
        <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 flex items-center gap-4 hover:shadow-md transition-shadow">
          <div className="w-13 h-13 rounded-full bg-emerald-600 text-white flex items-center justify-center shrink-0">
            <Utensils className="w-6 h-6" />
          </div>
          <div className="min-w-0 flex-1">
            <p className="text-xs font-medium text-slate-500">Menu Aktif</p>
            <div className="flex items-baseline gap-2.5 mt-1">
              <span className="font-display text-2xl font-bold text-slate-900 tabular-nums">
                {stats?.menuAktif ?? 0}
              </span>
              <span className="text-xs font-semibold text-emerald-700 bg-emerald-50 px-2 py-0.5 rounded-md tabular-nums">
                {todayMenus.length} terjadwal
              </span>
            </div>
          </div>
        </div>

        {/* Card 2: Pilihan Hari Ini */}
        <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 flex items-center gap-4 hover:shadow-md transition-shadow">
          <div className="w-13 h-13 rounded-full bg-blue-600 text-white flex items-center justify-center shrink-0">
            <Users className="w-6 h-6" />
          </div>
          <div className="min-w-0 flex-1">
            <p className="text-xs font-medium text-slate-500">Pilihan Hari Ini</p>
            <div className="flex items-baseline gap-2.5 mt-1">
              <span className="font-display text-2xl font-bold text-slate-900 tabular-nums">
                {stats?.pilihanHariIni ?? 0}
              </span>
              <span
                className={`inline-flex items-center gap-0.5 text-xs font-semibold px-2 py-0.5 rounded-md tabular-nums ${
                  (stats?.pilihanDeltaPercent ?? 0) >= 0
                    ? 'text-emerald-700 bg-emerald-50'
                    : 'text-amber-700 bg-amber-50'
                }`}
              >
                {(stats?.pilihanDeltaPercent ?? 0) >= 0 ? (
                  <TrendingUp className="w-3 h-3" />
                ) : (
                  <TrendingDown className="w-3 h-3" />
                )}
                {(stats?.pilihanDeltaPercent ?? 0) >= 0 ? '+' : ''}
                {stats?.pilihanDeltaPercent ?? 0}%
              </span>
            </div>
          </div>
        </div>

        {/* Card 3: Belum Memilih */}
        <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 flex items-center gap-4 hover:shadow-md transition-shadow">
          <div className="w-13 h-13 rounded-full bg-amber-500 text-white flex items-center justify-center shrink-0">
            <AlertCircle className="w-6 h-6" />
          </div>
          <div className="min-w-0 flex-1">
            <p className="text-xs font-medium text-slate-500">Belum Memilih</p>
            <div className="flex items-baseline gap-2.5 mt-1">
              <span className="font-display text-2xl font-bold text-slate-900 tabular-nums">
                {stats?.belumMemilih ?? 0}
              </span>
              <span className="text-xs font-medium text-amber-700 bg-amber-50 px-2 py-0.5 rounded-md tabular-nums">
                dari {stats?.totalMahasiswa ?? 0} mhs
              </span>
            </div>
          </div>
        </div>

        {/* Card 4: Menu Terpopuler */}
        <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 flex items-center gap-4 hover:shadow-md transition-shadow">
          <div className="w-13 h-13 rounded-full bg-[#10B981] text-white flex items-center justify-center shrink-0">
            <Star className="w-6 h-6" />
          </div>
          <div className="min-w-0 flex-1">
            <p className="text-xs font-medium text-slate-500">Menu Terpopuler</p>
            <div className="flex items-center gap-1.5 mt-1">
              <span className="font-display text-base sm:text-lg font-bold text-slate-900 truncate">
                {stats?.menuTerpopuler ?? 'Belum Ada'}
              </span>
              <Flame className="w-4 h-4 text-orange-500 shrink-0" />
            </div>
            <p className="text-[11px] text-slate-500 tabular-nums">
              {stats?.menuTerpopulerCount ?? 0} pilihan mahasiswa
            </p>
          </div>
        </div>
      </section>

      {/* Row 1: Menu Hari Ini + Distribusi Pilihan Menu */}
      <section className="grid grid-cols-1 xl:grid-cols-12 gap-5">
        {/* Menu Hari Ini */}
        <div className="xl:col-span-7 bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 sm:p-6 flex flex-col">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div className="flex items-center gap-2.5">
              <Utensils className="w-5 h-5 text-[#064E3B]" />
              <h2 className="font-display text-lg font-bold text-slate-900">Menu Hari Ini</h2>
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onOpenAddMenu}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-[#064E3B] hover:bg-[#053f30] text-white text-xs font-semibold transition-colors whitespace-nowrap shrink-0"
              >
                <Plus className="w-3.5 h-3.5" />
                Tambah Menu
              </button>
              <button
                type="button"
                onClick={() => onNavigate('menu-harian')}
                className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-700 hover:text-[#064E3B] px-2 py-1.5 whitespace-nowrap shrink-0"
              >
                Lihat Semua
                <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>

          {todayMenus.length === 0 ? (
            <div className="flex-1 flex flex-col items-center justify-center py-10 text-center border border-dashed border-slate-200 rounded-xl">
              <Utensils className="w-8 h-8 text-slate-300 mb-2" />
              <p className="text-sm font-medium text-slate-600">
                Belum ada menu dijadwalkan untuk hari ini.
              </p>
              <button
                type="button"
                onClick={onOpenAddMenu}
                className="mt-3 px-4 py-2 rounded-xl bg-emerald-600 text-white text-xs font-semibold hover:bg-emerald-700"
              >
                Tambah Menu Pertama
              </button>
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 xl:grid-cols-2 2xl:grid-cols-4 gap-3.5">
              {todayMenus.slice(0, 4).map((dm) => {
                const available = dm.statusKetersediaan === 'TERSEDIA';
                return (
                  <div
                    key={dm.dailyMenuId}
                    className="group rounded-xl border border-slate-200/80 bg-white overflow-hidden hover:shadow-md transition-all flex flex-col"
                  >
                    <div className="relative aspect-[4/3] overflow-hidden bg-slate-100">
                      <FoodImage
                        src={dm.foto}
                        alt={dm.namaMenu}
                        className="w-full h-full group-hover:scale-[1.03] transition-transform duration-200"
                      />
                      <div className="absolute top-2 right-2 flex items-center gap-1 opacity-100 sm:opacity-0 sm:group-hover:opacity-100 transition-opacity">
                        <button
                          type="button"
                          onClick={() => handleEditCard(dm)}
                          aria-label={`Edit ${dm.namaMenu}`}
                          className="p-1.5 rounded-lg bg-white/95 text-slate-700 hover:text-[#064E3B] shadow-sm"
                        >
                          <Edit3 className="w-3.5 h-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => onDeleteMenu(dm.menuId, dm.namaMenu)}
                          aria-label={`Hapus ${dm.namaMenu}`}
                          className="p-1.5 rounded-lg bg-white/95 text-slate-700 hover:text-red-600 shadow-sm"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </div>
                    <div className="p-3 flex-1 flex flex-col justify-between">
                      <div>
                        <h3 className="font-display font-bold text-sm text-slate-900 line-clamp-1">
                          {dm.namaMenu}
                        </h3>
                        <p className="text-xs font-semibold text-emerald-700 mt-0.5 tabular-nums">
                          {formatRupiah(dm.harga)}
                        </p>
                      </div>
                      <div className="flex items-center justify-between gap-2 mt-2.5 pt-2 border-t border-slate-100">
                        <span className="text-[11px] font-medium text-slate-500 tabular-nums">
                          {dm.selectionCount} dipilih
                        </span>
                        <span
                          className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-[11px] font-semibold ${
                            available
                              ? 'bg-emerald-50 text-emerald-700'
                              : 'bg-red-50 text-red-700'
                          }`}
                        >
                          {available ? (
                            <CheckCircle2 className="w-3 h-3" />
                          ) : (
                            <XCircle className="w-3 h-3" />
                          )}
                          {available ? 'Tersedia' : 'Habis'}
                        </span>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Distribusi Pilihan Menu (Donut Chart) */}
        <div className="xl:col-span-5 bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 sm:p-6 flex flex-col justify-between">
          <div className="flex items-center justify-between gap-3 mb-4">
            <div className="flex items-center gap-2.5">
              <PieChart className="w-5 h-5 text-[#064E3B]" />
              <h2 className="font-display text-lg font-bold text-slate-900">
                Distribusi Pilihan Menu
              </h2>
            </div>
            <span className="text-xs text-slate-500 tabular-nums">
              {totalDistribution} total
            </span>
          </div>

          {donutSegments.length === 0 ? (
            <div className="flex-1 flex flex-col items-center justify-center py-8 text-center text-slate-500 text-sm">
              Belum ada pilihan mahasiswa hari ini.
            </div>
          ) : (
            <div className="flex flex-col sm:flex-row items-center gap-6 my-auto">
              <div className="relative w-44 h-44 shrink-0">
                <svg viewBox="0 0 144 144" className="w-full h-full -rotate-90">
                  <circle
                    cx="72"
                    cy="72"
                    r="56"
                    fill="none"
                    stroke="#F1F5F9"
                    strokeWidth="22"
                  />
                  {donutSegments.map((seg) => {
                    const active = hoveredSlice === seg.idx;
                    return (
                      <circle
                        key={seg.menuId}
                        cx="72"
                        cy="72"
                        r={seg.radius}
                        fill="none"
                        stroke={seg.color}
                        strokeWidth={active ? 25 : 22}
                        strokeDasharray={`${seg.dashLength} ${seg.circumference}`}
                        strokeDashoffset={seg.dashOffset}
                        className="transition-all duration-150 cursor-pointer"
                        onMouseEnter={() => setHoveredSlice(seg.idx)}
                        onMouseLeave={() => setHoveredSlice(null)}
                      />
                    );
                  })}
                </svg>
                <div className="absolute inset-0 flex flex-col items-center justify-center text-center pointer-events-none">
                  <span className="font-display text-2xl font-bold text-slate-900 tabular-nums">
                    {hoveredSlice !== null && donutSegments[hoveredSlice]
                      ? donutSegments[hoveredSlice].count
                      : totalDistribution}
                  </span>
                  <span className="text-[11px] font-medium text-slate-500">
                    {hoveredSlice !== null && donutSegments[hoveredSlice]
                      ? `${donutSegments[hoveredSlice].percentage}%`
                      : 'Total Pilihan'}
                  </span>
                </div>
              </div>

              <div className="flex-1 w-full space-y-2.5">
                {donutSegments.map((seg) => (
                  <div
                    key={seg.menuId}
                    onMouseEnter={() => setHoveredSlice(seg.idx)}
                    onMouseLeave={() => setHoveredSlice(null)}
                    className={`flex items-center justify-between gap-2 px-2.5 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      hoveredSlice === seg.idx ? 'bg-slate-50' : ''
                    }`}
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <span
                        className="w-2.5 h-2.5 rounded-full shrink-0"
                        style={{ backgroundColor: seg.color }}
                      />
                      <span className="text-xs sm:text-sm font-medium text-slate-700 truncate">
                        {seg.namaMenu}
                      </span>
                    </div>
                    <div className="flex items-center gap-2 shrink-0 tabular-nums">
                      <span className="text-xs text-slate-400">({seg.count})</span>
                      <span className="text-xs sm:text-sm font-bold text-slate-900">
                        {seg.percentage}%
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      </section>

      {/* Row 2: Riwayat Pilihan + Statistik 7 Hari Terakhir */}
      <section className="grid grid-cols-1 xl:grid-cols-12 gap-5">
        {/* Riwayat Pilihan */}
        <div className="xl:col-span-6 bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 sm:p-6 flex flex-col">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div className="flex items-center gap-2.5">
              <History className="w-5 h-5 text-[#064E3B]" />
              <h2 className="font-display text-lg font-bold text-slate-900">
                Riwayat Pilihan
              </h2>
            </div>
            <button
              type="button"
              onClick={() => onNavigate('riwayat')}
              className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-700 hover:text-[#064E3B] whitespace-nowrap shrink-0"
            >
              Lihat Semua
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="flex flex-col sm:flex-row gap-2 mb-3">
            <div className="relative flex-1">
              <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={historySearch}
                onChange={(e) => setHistorySearch(e.target.value)}
                placeholder="Cari nama atau NIM..."
                className="w-full pl-8 pr-3 py-1.5 rounded-lg border border-slate-200 text-xs focus:outline-none focus:ring-2 focus:ring-emerald-500/20 focus:border-[#10B981]"
              />
            </div>
            <select
              value={historyMenuFilter}
              onChange={(e) => setHistoryMenuFilter(e.target.value)}
              className="px-2.5 py-1.5 rounded-lg border border-slate-200 text-xs bg-white text-slate-700 focus:outline-none focus:border-[#10B981]"
            >
              <option value="ALL">Semua Menu</option>
              {todayMenus.map((m) => (
                <option key={m.menuId} value={String(m.menuId)}>
                  {m.namaMenu}
                </option>
              ))}
            </select>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-100 text-[11px] font-semibold text-slate-500">
                  <th className="py-2.5 pr-3">Nama Mahasiswa</th>
                  <th className="py-2.5 px-2">NIM</th>
                  <th className="py-2.5 px-2">Menu</th>
                  <th className="py-2.5 px-2 text-right">Waktu</th>
                  <th className="py-2.5 pl-2 text-right">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 text-xs sm:text-sm">
                {filteredRecentSelections.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="py-8 text-center text-slate-500 text-xs">
                      Tidak ada riwayat pilihan yang sesuai filter.
                    </td>
                  </tr>
                ) : (
                  filteredRecentSelections.slice(0, 5).map((row) => (
                    <tr key={row.id} className="hover:bg-slate-50/80 transition-colors">
                      <td className="py-2.5 pr-3 font-medium text-slate-900 whitespace-nowrap">
                        {row.studentName}
                      </td>
                      <td className="py-2.5 px-2 font-mono text-xs text-slate-500 tabular-nums whitespace-nowrap">
                        {row.nim}
                      </td>
                      <td className="py-2.5 px-2 text-slate-700 whitespace-nowrap">
                        {row.namaMenu}
                      </td>
                      <td className="py-2.5 px-2 text-right font-mono text-xs text-slate-500 tabular-nums whitespace-nowrap">
                        {formatTimeWib(row.updatedAt)}
                      </td>
                      <td className="py-2.5 pl-2 text-right whitespace-nowrap">
                        <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-emerald-50 text-emerald-700 text-[11px] font-semibold">
                          <CheckCircle2 className="w-3 h-3" />
                          Terkonfirmasi
                        </span>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>

        {/* Statistik Pilihan Menu (7 Hari Terakhir) */}
        <div className="xl:col-span-6 bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 sm:p-6 flex flex-col justify-between">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div className="flex items-center gap-2.5">
              <BarChart3 className="w-5 h-5 text-[#064E3B]" />
              <h2 className="font-display text-lg font-bold text-slate-900">
                Statistik Pilihan Menu (7 Hari Terakhir)
              </h2>
            </div>
            <button
              type="button"
              onClick={() => onNavigate('analisis-ai')}
              className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-700 hover:text-[#064E3B] whitespace-nowrap shrink-0"
            >
              Lihat Detail
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="relative pt-4">
            <div className="grid grid-cols-7 gap-2 sm:gap-3 items-end h-48 border-b border-slate-200 pb-2">
              {(summary?.weeklyTrend ?? []).map((day, idx) => {
                const heightPct = Math.max(8, Math.round((day.count / maxTrendCount) * 100));
                const isHovered = hoveredBarIdx === idx;
                return (
                  <div
                    key={day.tanggal}
                    className="relative flex flex-col items-center justify-end h-full group cursor-pointer"
                    onMouseEnter={() => setHoveredBarIdx(idx)}
                    onMouseLeave={() => setHoveredBarIdx(null)}
                  >
                    <span className="text-[11px] font-bold text-slate-700 mb-1 tabular-nums">
                      {day.count}
                    </span>
                    <div
                      className={`w-full max-w-[38px] rounded-t-lg transition-all duration-150 ${
                        isHovered
                          ? 'bg-gradient-to-t from-[#064E3B] to-[#10B981] shadow-sm'
                          : 'bg-gradient-to-t from-[#10B981] to-[#34D399]'
                      }`}
                      style={{ height: `${heightPct}%` }}
                    />
                  </div>
                );
              })}
            </div>

            <div className="grid grid-cols-7 gap-2 sm:gap-3 pt-2 text-center">
              {(summary?.weeklyTrend ?? []).map((day) => (
                <span key={day.tanggal} className="text-xs font-medium text-slate-500">
                  {day.hari}
                </span>
              ))}
            </div>

            {/* Detail bar summary strip */}
            <div className="mt-3 pt-3 border-t border-slate-100 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-600">
              {hoveredBarIdx !== null && summary?.weeklyTrend[hoveredBarIdx] ? (
                <>
                  <span>
                    <strong className="text-slate-900">
                      {summary.weeklyTrend[hoveredBarIdx].hari} (
                      {summary.weeklyTrend[hoveredBarIdx].tanggal})
                    </strong>
                    {' · '}Populer:{' '}
                    <strong className="text-[#064E3B]">
                      {summary.weeklyTrend[hoveredBarIdx].topMenu}
                    </strong>
                  </span>
                  <span className="font-mono tabular-nums">
                    Perubahan:{' '}
                    {summary.weeklyTrend[hoveredBarIdx].deltaFromPrev >= 0 ? '+' : ''}
                    {summary.weeklyTrend[hoveredBarIdx].deltaFromPrev}
                  </span>
                </>
              ) : (
                <>
                  <span>Arahkan kursor ke batang grafik untuk detail menu terpopuler harian</span>
                  <span className="font-mono tabular-nums text-emerald-700 font-semibold">
                    7 hari terakhir
                  </span>
                </>
              )}
            </div>
          </div>
        </div>
      </section>

      {/* Bottom Row: Aksi Cepat + KantinCheck Promo Banner */}
      <section className="grid grid-cols-1 xl:grid-cols-12 gap-5 items-stretch">
        <div className="xl:col-span-5 bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5">
          <h2 className="font-display text-sm font-bold text-slate-900 mb-3">Aksi Cepat</h2>
          <div className="grid grid-cols-2 sm:grid-cols-4 xl:grid-cols-2 2xl:grid-cols-4 gap-2.5">
            <button
              type="button"
              onClick={onOpenAddMenu}
              className="flex flex-col items-center justify-center gap-2 p-3 rounded-xl border border-slate-200/80 bg-slate-50/70 hover:bg-emerald-50 hover:border-emerald-200 text-slate-800 transition-colors text-center"
            >
              <span className="w-8 h-8 rounded-lg bg-emerald-100 text-[#064E3B] flex items-center justify-center">
                <Plus className="w-4 h-4" />
              </span>
              <span className="text-xs font-semibold leading-tight">Tambah Menu</span>
            </button>

            <button
              type="button"
              onClick={() => onNavigate('pilihan-menu')}
              className="flex flex-col items-center justify-center gap-2 p-3 rounded-xl border border-slate-200/80 bg-slate-50/70 hover:bg-blue-50 hover:border-blue-200 text-slate-800 transition-colors text-center"
            >
              <span className="w-8 h-8 rounded-lg bg-blue-100 text-blue-700 flex items-center justify-center">
                <ClipboardCheck className="w-4 h-4" />
              </span>
              <span className="text-xs font-semibold leading-tight">Kelola Pilihan</span>
            </button>

            <button
              type="button"
              onClick={() => onNavigate('riwayat')}
              className="flex flex-col items-center justify-center gap-2 p-3 rounded-xl border border-slate-200/80 bg-slate-50/70 hover:bg-violet-50 hover:border-violet-200 text-slate-800 transition-colors text-center"
            >
              <span className="w-8 h-8 rounded-lg bg-violet-100 text-violet-700 flex items-center justify-center">
                <FileBarChart2 className="w-4 h-4" />
              </span>
              <span className="text-xs font-semibold leading-tight">Lihat Laporan</span>
            </button>

            <button
              type="button"
              onClick={() => onNavigate('pengaturan')}
              className="flex flex-col items-center justify-center gap-2 p-3 rounded-xl border border-slate-200/80 bg-slate-50/70 hover:bg-slate-100 text-slate-800 transition-colors text-center"
            >
              <span className="w-8 h-8 rounded-lg bg-slate-200/70 text-slate-700 flex items-center justify-center">
                <Settings className="w-4 h-4" />
              </span>
              <span className="text-xs font-semibold leading-tight">Pengaturan</span>
            </button>
          </div>
        </div>

        <div className="xl:col-span-7 rounded-2xl bg-gradient-to-r from-[#ECFDF5] to-[#D1FAE5] border border-emerald-200/80 p-5 sm:p-6 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            <div className="w-12 h-12 rounded-xl bg-[#064E3B] text-white flex items-center justify-center shrink-0">
              <Utensils className="w-6 h-6" />
            </div>
            <div>
              <h3 className="font-display text-lg font-bold text-[#064E3B]">KantinCheck</h3>
              <p className="text-xs sm:text-sm text-slate-700 mt-0.5 max-w-md">
                KantinCheck — Solusi digital untuk pencatatan menu dan pilihan menu harian di kampus.
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => onNavigate('analisis-ai')}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-[#064E3B] hover:bg-[#053f30] text-white text-xs sm:text-sm font-semibold transition-colors whitespace-nowrap shrink-0"
          >
            Mulai Sekarang
            <ArrowRight className="w-4 h-4" />
          </button>
        </div>
      </section>
    </div>
  );
};
