import React, { useEffect, useMemo, useState } from 'react';
import {
  Calendar,
  CheckCircle2,
  Edit3,
  Plus,
  Search,
  ToggleLeft,
  ToggleRight,
  Trash2,
  Utensils,
  XCircle,
} from 'lucide-react';
import { api, formatRupiah } from '../api.ts';
import type { DailyMenuWithDetails, MenuItem } from '../types.ts';
import { FoodImage } from './FoodImage.tsx';

interface MenuHarianPageProps {
  todayDate: string;
  onOpenAddMenu: () => void;
  onOpenEditMenu: (menu: MenuItem) => void;
  onDeleteMenu: (menuId: number, menuName: string) => void;
  onNotify: (type: 'success' | 'error', message: string) => void;
  refreshSignal: number;
}

export const MenuHarianPage: React.FC<MenuHarianPageProps> = ({
  todayDate,
  onOpenAddMenu,
  onOpenEditMenu,
  onDeleteMenu,
  onNotify,
  refreshSignal,
}) => {
  const [selectedDate, setSelectedDate] = useState(todayDate);
  const [allMenus, setAllMenus] = useState<MenuItem[]>([]);
  const [dailyMenus, setDailyMenus] = useState<DailyMenuWithDetails[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [filterMode, setFilterMode] = useState<'ALL' | 'TERSEDIA' | 'HABIS' | 'DAILY'>('ALL');
  const [busyId, setBusyId] = useState<number | null>(null);

  const loadData = async () => {
    setLoading(true);
    try {
      const [menusRes, dailyRes] = await Promise.all([
        api.listMenus(),
        api.listDailyMenus(selectedDate),
      ]);
      setAllMenus(menusRes.menus);
      setDailyMenus(dailyRes.dailyMenus);
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal memuat data menu.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [selectedDate, refreshSignal]);

  const dailyByMenuId = useMemo(() => {
    const map = new Map<number, DailyMenuWithDetails>();
    for (const dm of dailyMenus) {
      map.set(dm.menuId, dm);
    }
    return map;
  }, [dailyMenus]);

  const filteredMenus = useMemo(() => {
    const q = search.trim().toLowerCase();
    return allMenus.filter((m) => {
      const matchSearch =
        !q ||
        m.namaMenu.toLowerCase().includes(q) ||
        m.kategori.toLowerCase().includes(q) ||
        m.deskripsi.toLowerCase().includes(q);
      if (!matchSearch) return false;

      if (filterMode === 'TERSEDIA') return m.statusKetersediaan === 'TERSEDIA';
      if (filterMode === 'HABIS') return m.statusKetersediaan === 'HABIS';
      if (filterMode === 'DAILY') {
        const dm = dailyByMenuId.get(m.id);
        return dm?.dailyStatus === 'AKTIF';
      }
      return true;
    });
  }, [allMenus, search, filterMode, dailyByMenuId]);

  const handleToggleAvailability = async (menu: MenuItem) => {
    setBusyId(menu.id);
    const nextStatus = menu.statusKetersediaan === 'TERSEDIA' ? 'HABIS' : 'TERSEDIA';
    try {
      await api.updateMenu(menu.id, { statusKetersediaan: nextStatus });
      onNotify(
        'success',
        `Status "${menu.namaMenu}" diubah menjadi ${nextStatus === 'TERSEDIA' ? 'Tersedia' : 'Habis'}.`,
      );
      await loadData();
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal mengubah ketersediaan.');
    } finally {
      setBusyId(null);
    }
  };

  const handleToggleDailySchedule = async (menu: MenuItem) => {
    setBusyId(menu.id);
    const existing = dailyByMenuId.get(menu.id);
    const nextStatus = existing?.dailyStatus === 'AKTIF' ? 'NONAKTIF' : 'AKTIF';
    try {
      await api.setDailyMenuStatus({
        menuId: menu.id,
        tanggal: selectedDate,
        status: nextStatus,
      });
      onNotify(
        'success',
        nextStatus === 'AKTIF'
          ? `"${menu.namaMenu}" diaktifkan pada menu tanggal ${selectedDate}.`
          : `"${menu.namaMenu}" dinonaktifkan dari jadwal tanggal ${selectedDate}.`,
      );
      await loadData();
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal memperbarui jadwal menu.');
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="space-y-5">
      {/* Page Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 sm:p-6">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">Menu Harian</h1>
          <p className="text-sm text-slate-500 mt-1">
            Kelola katalog hidangan kantin, harga, foto, ketersediaan, dan jadwal per tanggal.
          </p>
        </div>
        <button
          type="button"
          onClick={onOpenAddMenu}
          className="inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-[#064E3B] hover:bg-[#053f30] text-white text-sm font-semibold transition-colors whitespace-nowrap shrink-0"
        >
          <Plus className="w-4 h-4" />
          Tambah Menu Baru
        </button>
      </div>

      {/* Filters Toolbar */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-3">
        <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3 flex-1">
          <div className="relative flex-1 max-w-md">
            <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Cari nama makanan, kategori, atau deskripsi..."
              className="w-full pl-10 pr-4 py-2 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500/20 focus:border-[#10B981]"
            />
          </div>

          <div className="flex items-center gap-2">
            <Calendar className="w-4 h-4 text-slate-400 shrink-0" />
            <input
              type="date"
              value={selectedDate}
              onChange={(e) => setSelectedDate(e.target.value)}
              aria-label="Tanggal Jadwal Menu"
              className="px-3 py-2 rounded-xl border border-slate-200 text-sm font-mono focus:outline-none focus:border-[#10B981]"
            />
          </div>
        </div>

        <div className="flex items-center gap-1 p-1 bg-slate-100 rounded-xl overflow-x-auto">
          {(
            [
              { id: 'ALL', label: 'Semua' },
              { id: 'DAILY', label: 'Jadwal Tanggal Ini' },
              { id: 'TERSEDIA', label: 'Tersedia' },
              { id: 'HABIS', label: 'Habis' },
            ] as const
          ).map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setFilterMode(tab.id)}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
                filterMode === tab.id
                  ? 'bg-white text-[#064E3B] shadow-sm'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {/* Menu Grid */}
      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4 animate-pulse">
          {[1, 2, 3, 4, 5, 6].map((i) => (
            <div key={i} className="h-72 rounded-2xl bg-white border border-slate-200/70" />
          ))}
        </div>
      ) : filteredMenus.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200/80 p-12 text-center">
          <Utensils className="w-10 h-10 text-slate-300 mx-auto mb-3" />
          <h3 className="font-display text-lg font-bold text-slate-800">
            Menu tidak ditemukan
          </h3>
          <p className="text-sm text-slate-500 mt-1">
            Ubah kata kunci pencarian atau tambahkan menu makanan baru untuk kantin.
          </p>
          <button
            type="button"
            onClick={onOpenAddMenu}
            className="mt-4 px-4 py-2 rounded-xl bg-[#064E3B] text-white text-xs font-semibold hover:bg-[#053f30]"
          >
            Tambah Menu
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5">
          {filteredMenus.map((menu) => {
            const dailyInfo = dailyByMenuId.get(menu.id);
            const isScheduledActive = dailyInfo?.dailyStatus === 'AKTIF';
            const isAvailable = menu.statusKetersediaan === 'TERSEDIA';
            const isBusy = busyId === menu.id;

            return (
              <div
                key={menu.id}
                className="bg-white rounded-2xl border border-slate-200/80 shadow-sm overflow-hidden flex flex-col hover:shadow-md transition-shadow"
              >
                <div className="relative aspect-[16/10] bg-slate-100 overflow-hidden">
                  <FoodImage src={menu.foto} alt={menu.namaMenu} className="w-full h-full" />
                  <div className="absolute top-3 right-3 flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => onOpenEditMenu(menu)}
                      aria-label={`Edit ${menu.namaMenu}`}
                      className="p-2 rounded-xl bg-white/95 text-slate-700 hover:text-[#064E3B] shadow-sm transition-colors"
                    >
                      <Edit3 className="w-4 h-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => onDeleteMenu(menu.id, menu.namaMenu)}
                      aria-label={`Hapus ${menu.namaMenu}`}
                      className="p-2 rounded-xl bg-white/95 text-slate-700 hover:text-red-600 shadow-sm transition-colors"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>

                <div className="p-5 flex-1 flex flex-col justify-between gap-4">
                  <div>
                    <div className="flex items-start justify-between gap-3">
                      <div>
                        <p className="text-xs text-slate-500">{menu.kategori}</p>
                        <h3 className="font-display text-lg font-bold text-slate-900 mt-0.5">
                          {menu.namaMenu}
                        </h3>
                      </div>
                      <span className="font-mono text-base font-bold text-[#064E3B] tabular-nums shrink-0">
                        {formatRupiah(menu.harga)}
                      </span>
                    </div>
                    <p className="text-xs text-slate-500 mt-2 line-clamp-2 leading-relaxed">
                      {menu.deskripsi || 'Hidangan segar kantin Institut Teknologi Del.'}
                    </p>
                  </div>

                  <div className="space-y-2.5 pt-3 border-t border-slate-100">
                    <div className="flex items-center justify-between text-xs">
                      <span className="text-slate-600 font-medium">Ketersediaan Stok</span>
                      <button
                        type="button"
                        disabled={isBusy}
                        onClick={() => handleToggleAvailability(menu)}
                        className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg font-semibold transition-colors ${
                          isAvailable
                            ? 'bg-emerald-50 text-emerald-700 hover:bg-emerald-100'
                            : 'bg-red-50 text-red-700 hover:bg-red-100'
                        }`}
                      >
                        {isAvailable ? (
                          <CheckCircle2 className="w-3.5 h-3.5" />
                        ) : (
                          <XCircle className="w-3.5 h-3.5" />
                        )}
                        {isAvailable ? 'Tersedia' : 'Habis'}
                      </button>
                    </div>

                    <div className="flex items-center justify-between text-xs">
                      <span className="text-slate-600 font-medium">
                        Aktif ({selectedDate})
                        {dailyInfo ? ` · ${dailyInfo.selectionCount} dipilih` : ''}
                      </span>
                      <button
                        type="button"
                        disabled={isBusy}
                        onClick={() => handleToggleDailySchedule(menu)}
                        className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg font-semibold transition-colors ${
                          isScheduledActive
                            ? 'bg-[#064E3B] text-white hover:bg-[#053f30]'
                            : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                        }`}
                      >
                        {isScheduledActive ? (
                          <ToggleRight className="w-4 h-4" />
                        ) : (
                          <ToggleLeft className="w-4 h-4" />
                        )}
                        {isScheduledActive ? 'Aktif' : 'Nonaktif'}
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
