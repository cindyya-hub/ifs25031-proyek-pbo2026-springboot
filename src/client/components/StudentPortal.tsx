import React, { useEffect, useState } from 'react';
import {
  Calendar,
  CheckCircle2,
  Clock,
  History,
  Lock,
  LogOut,
  Settings,
  Unlock,
  Utensils,
  XCircle,
} from 'lucide-react';
import {
  api,
  formatDateIdLong,
  formatDateIdShort,
  formatRupiah,
  formatTimeWib,
} from '../api.ts';
import type {
  AuthSessionUser,
  DailyMenuWithDetails,
  SelectionPeriod,
  SelectionRecordDetail,
} from '../types.ts';
import { BrandLogo } from './BrandLogo.tsx';
import { FoodImage } from './FoodImage.tsx';
import { SettingsPage } from './SettingsPage.tsx';

interface StudentPortalProps {
  user: AuthSessionUser;
  onUserUpdated: (user: AuthSessionUser) => void;
  onLogout: () => void;
  onNotify: (type: 'success' | 'error', message: string) => void;
}

export const StudentPortal: React.FC<StudentPortalProps> = ({
  user,
  onUserUpdated,
  onLogout,
  onNotify,
}) => {
  const [tab, setTab] = useState<'menu' | 'history' | 'settings'>('menu');
  const [today, setToday] = useState('');
  const [period, setPeriod] = useState<SelectionPeriod | null>(null);
  const [todaySelection, setTodaySelection] = useState<SelectionRecordDetail | null>(null);
  const [dailyMenus, setDailyMenus] = useState<DailyMenuWithDetails[]>([]);
  const [history, setHistory] = useState<SelectionRecordDetail[]>([]);
  const [loading, setLoading] = useState(true);
  const [selectingId, setSelectingId] = useState<number | null>(null);

  const loadStudentData = async () => {
    setLoading(true);
    try {
      const res = await api.getStudentOverview();
      setToday(res.today);
      setPeriod(res.period);
      setTodaySelection(res.todaySelection);
      setDailyMenus(res.dailyMenus);
      setHistory(res.history);
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal memuat menu mahasiswa.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadStudentData();
  }, []);

  const handleSelectMenu = async (dm: DailyMenuWithDetails) => {
    if (!today) return;
    setSelectingId(dm.dailyMenuId);
    try {
      await api.selectStudentMenu(dm.dailyMenuId, today);
      onNotify('success', `Pilihan "${dm.namaMenu}" berhasil dicatat untuk hari ini!`);
      await loadStudentData();
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal memilih menu.');
    } finally {
      setSelectingId(null);
    }
  };

  const isPeriodOpen = period?.status === 'OPEN';

  return (
    <div className="min-h-screen bg-[#F8FAFC] flex flex-col">
      {/* Top Bar */}
      <header className="bg-[#064E3B] text-white sticky top-0 z-30 shadow-sm">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <BrandLogo variant="light" size="sm" />

          <nav className="flex items-center gap-1 sm:gap-2">
            <button
              type="button"
              onClick={() => setTab('menu')}
              className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs sm:text-sm font-semibold transition-colors whitespace-nowrap shrink-0 ${
                tab === 'menu'
                  ? 'bg-[#10B981] text-white'
                  : 'text-emerald-100 hover:bg-white/10'
              }`}
            >
              <Utensils className="w-4 h-4" />
              Menu Hari Ini
            </button>
            <button
              type="button"
              onClick={() => setTab('history')}
              className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs sm:text-sm font-semibold transition-colors whitespace-nowrap shrink-0 ${
                tab === 'history'
                  ? 'bg-[#10B981] text-white'
                  : 'text-emerald-100 hover:bg-white/10'
              }`}
            >
              <History className="w-4 h-4" />
              Riwayat Saya
            </button>
            <button
              type="button"
              onClick={() => setTab('settings')}
              className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs sm:text-sm font-semibold transition-colors whitespace-nowrap shrink-0 ${
                tab === 'settings'
                  ? 'bg-[#10B981] text-white'
                  : 'text-emerald-100 hover:bg-white/10'
              }`}
            >
              <Settings className="w-4 h-4" />
              <span className="hidden sm:inline">Akun</span>
            </button>
          </nav>

          <div className="flex items-center gap-3 shrink-0">
            <div className="hidden md:block text-right">
              <p className="text-xs font-semibold text-white leading-none">{user.nama}</p>
              <p className="text-[11px] font-mono text-emerald-200 mt-0.5 tabular-nums">
                {user.nim ?? user.username}
              </p>
            </div>
            <button
              type="button"
              onClick={onLogout}
              aria-label="Keluar akun"
              className="p-2 rounded-lg bg-white/10 hover:bg-white/20 text-white transition-colors"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-6xl w-full mx-auto px-4 sm:px-6 py-6 sm:py-8">
        {tab === 'menu' && (
          <div className="space-y-6">
            {/* Greeting + Period Banner */}
            <div className="rounded-2xl bg-gradient-to-r from-[#ECFDF5] to-[#D1FAE5] border border-emerald-200/80 p-6 flex flex-col md:flex-row md:items-center justify-between gap-4">
              <div>
                <p className="text-xs font-medium text-emerald-800 flex items-center gap-1.5">
                  <Calendar className="w-3.5 h-3.5" />
                  {today ? formatDateIdLong(today) : 'Hari Ini'} · Institut Teknologi Del
                </p>
                <h1 className="font-display text-2xl sm:text-3xl font-bold text-slate-900 mt-1">
                  Halo, {user.nama.split(' ')[0]} 👋
                </h1>
                <p className="text-sm text-slate-600 mt-1">
                  Pilih satu hidangan favorit Anda untuk makan siang hari ini.
                </p>
              </div>

              {period && (
                <div
                  className={`px-4 py-3 rounded-xl border text-xs sm:text-sm flex items-center gap-3 shrink-0 ${
                    isPeriodOpen
                      ? 'bg-white border-emerald-200 text-[#064E3B]'
                      : 'bg-red-50 border-red-200 text-red-700'
                  }`}
                >
                  {isPeriodOpen ? (
                    <Unlock className="w-5 h-5 text-[#10B981] shrink-0" />
                  ) : (
                    <Lock className="w-5 h-5 text-red-600 shrink-0" />
                  )}
                  <div>
                    <p className="font-bold">
                      {isPeriodOpen ? 'Periode Pemilihan Dibuka' : 'Periode Pemilihan Ditutup'}
                    </p>
                    <p className="text-xs opacity-80 flex items-center gap-1 font-mono tabular-nums mt-0.5">
                      <Clock className="w-3 h-3" />
                      {period.waktuMulai} – {period.waktuSelesai} WIB
                    </p>
                  </div>
                </div>
              )}
            </div>

            {/* Active Selection Banner */}
            {todaySelection && (
              <div className="bg-white rounded-2xl border border-emerald-300 shadow-sm p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="flex items-center gap-4">
                  <FoodImage
                    src={todaySelection.foto}
                    alt={todaySelection.namaMenu}
                    className="w-20 h-16 rounded-xl border border-slate-200 shrink-0"
                  />
                  <div>
                    <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-700">
                      <CheckCircle2 className="w-4 h-4" />
                      Pilihan Aktif Anda Hari Ini
                    </div>
                    <h2 className="font-display text-lg font-bold text-slate-900 mt-0.5">
                      {todaySelection.namaMenu}
                    </h2>
                    <p className="text-xs text-slate-500 tabular-nums">
                      {formatRupiah(todaySelection.harga)} · Dicatat pukul{' '}
                      {formatTimeWib(todaySelection.updatedAt)} WIB
                    </p>
                  </div>
                </div>
                <p className="text-xs text-slate-500 max-w-xs">
                  {isPeriodOpen
                    ? 'Anda masih dapat mengganti pilihan dengan menekan tombol menu lain di bawah sebelum batas waktu berakhir.'
                    : 'Periode telah berakhir; pilihan Anda sudah dikunci.'}
                </p>
              </div>
            )}

            {/* Menu Cards */}
            {loading ? (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5 animate-pulse">
                {[1, 2, 3].map((i) => (
                  <div key={i} className="h-72 rounded-2xl bg-white border border-slate-200" />
                ))}
              </div>
            ) : dailyMenus.length === 0 ? (
              <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center">
                <Utensils className="w-10 h-10 text-slate-300 mx-auto mb-3" />
                <p className="font-display font-bold text-slate-800">
                  Belum ada menu yang dibuka untuk hari ini.
                </p>
              </div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
                {dailyMenus.map((dm) => {
                  const isAvailable = dm.statusKetersediaan === 'TERSEDIA';
                  const isSelected = todaySelection?.dailyMenuId === dm.dailyMenuId;
                  const canSelect = isPeriodOpen && isAvailable;
                  const isBusy = selectingId === dm.dailyMenuId;

                  return (
                    <div
                      key={dm.dailyMenuId}
                      className={`bg-white rounded-2xl border overflow-hidden flex flex-col transition-all ${
                        isSelected
                          ? 'border-[#10B981] ring-2 ring-emerald-500/20 shadow-md'
                          : 'border-slate-200/80 shadow-sm hover:shadow-md'
                      }`}
                    >
                      <div className="relative aspect-[16/10] bg-slate-100">
                        <FoodImage
                          src={dm.foto}
                          alt={dm.namaMenu}
                          className="w-full h-full"
                        />
                      </div>
                      <div className="p-5 flex-1 flex flex-col justify-between gap-4">
                        <div>
                          <div className="flex items-start justify-between gap-2">
                            <div>
                              <p className="text-xs text-slate-500">{dm.kategori}</p>
                              <h3 className="font-display text-lg font-bold text-slate-900 mt-0.5">
                                {dm.namaMenu}
                              </h3>
                            </div>
                            <span className="font-mono text-base font-bold text-[#064E3B] tabular-nums shrink-0">
                              {formatRupiah(dm.harga)}
                            </span>
                          </div>
                          <p className="text-xs text-slate-500 mt-2 leading-relaxed line-clamp-2">
                            {dm.deskripsi || 'Menu segar kantin Institut Teknologi Del.'}
                          </p>
                        </div>

                        <div className="pt-3 border-t border-slate-100 flex items-center justify-between gap-3">
                          <span
                            className={`inline-flex items-center gap-1 text-xs font-semibold ${
                              isAvailable ? 'text-emerald-700' : 'text-red-600'
                            }`}
                          >
                            {isAvailable ? (
                              <CheckCircle2 className="w-3.5 h-3.5" />
                            ) : (
                              <XCircle className="w-3.5 h-3.5" />
                            )}
                            {isAvailable ? 'Tersedia' : 'Habis'}
                          </span>

                          <button
                            type="button"
                            disabled={!canSelect || isBusy || isSelected}
                            onClick={() => handleSelectMenu(dm)}
                            className={`px-4 py-2 rounded-xl text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
                              isSelected
                                ? 'bg-emerald-100 text-[#064E3B] cursor-default'
                                : canSelect
                                  ? 'bg-[#064E3B] hover:bg-[#053f30] text-white'
                                  : 'bg-slate-100 text-slate-400 cursor-not-allowed'
                            }`}
                          >
                            {isBusy
                              ? 'Menyimpan...'
                              : isSelected
                                ? 'Menu Terpilih'
                                : !isAvailable
                                  ? 'Tidak Tersedia'
                                  : !isPeriodOpen
                                    ? 'Periode Ditutup'
                                    : todaySelection
                                      ? 'Ganti ke Menu Ini'
                                      : 'Pilih Menu Ini'}
                          </button>
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {tab === 'history' && (
          <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm overflow-hidden">
            <div className="p-5 sm:p-6 border-b border-slate-100">
              <h2 className="font-display text-xl font-bold text-slate-900">
                Riwayat Pilihan Menu Saya
              </h2>
              <p className="text-xs sm:text-sm text-slate-500 mt-1">
                Daftar seluruh pilihan makan Anda di KantinCheck.
              </p>
            </div>

            {history.length === 0 ? (
              <div className="p-10 text-center text-sm text-slate-500">
                Anda belum memiliki riwayat pilihan menu.
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="bg-slate-50/70 border-b border-slate-200/80 text-xs font-semibold text-slate-500">
                      <th className="py-3 px-5">Tanggal</th>
                      <th className="py-3 px-4">Menu Dipilih</th>
                      <th className="py-3 px-4 text-right">Harga</th>
                      <th className="py-3 px-4 text-right">Waktu</th>
                      <th className="py-3 px-5 text-right">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 text-sm">
                    {history.map((item) => (
                      <tr key={item.id} className="hover:bg-slate-50/70">
                        <td className="py-3 px-5 font-mono text-xs text-slate-600 tabular-nums">
                          {formatDateIdShort(item.tanggal)}
                        </td>
                        <td className="py-3 px-4 font-semibold text-[#064E3B]">
                          {item.namaMenu}
                        </td>
                        <td className="py-3 px-4 text-right font-mono text-xs text-slate-700 tabular-nums">
                          {formatRupiah(item.harga)}
                        </td>
                        <td className="py-3 px-4 text-right font-mono text-xs text-slate-500 tabular-nums">
                          {formatTimeWib(item.updatedAt)} WIB
                        </td>
                        <td className="py-3 px-5 text-right">
                          <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-emerald-50 text-emerald-700 text-xs font-semibold">
                            <CheckCircle2 className="w-3 h-3" />
                            {item.status}
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        )}

        {tab === 'settings' && (
          <SettingsPage
            user={user}
            onUserUpdated={onUserUpdated}
            onLogout={onLogout}
            onNotify={onNotify}
          />
        )}
      </main>
    </div>
  );
};
