import React, { useEffect, useRef, useState } from 'react';
import {
  Bell,
  Calendar,
  ChevronDown,
  ClipboardCheck,
  History,
  LayoutDashboard,
  LogOut,
  Menu as MenuIcon,
  Settings,
  Sparkles,
  Utensils,
  X,
} from 'lucide-react';
import { api, formatDateIdLong, formatTimeWib } from '../api.ts';
import type { AuthSessionUser, DashboardSummary, MenuItem } from '../types.ts';
import { AIInsightsPage } from './AIInsightsPage.tsx';
import { BrandLogo } from './BrandLogo.tsx';
import { DashboardPage, type AdminRoute } from './DashboardPage.tsx';
import { MenuFormModal } from './MenuFormModal.tsx';
import { MenuHarianPage } from './MenuHarianPage.tsx';
import { PilihanMenuPage } from './PilihanMenuPage.tsx';
import { RiwayatPage } from './RiwayatPage.tsx';
import { SettingsPage } from './SettingsPage.tsx';

interface AdminShellProps {
  user: AuthSessionUser;
  onUserUpdated: (user: AuthSessionUser) => void;
  onLogout: () => void;
  onNotify: (type: 'success' | 'error', message: string) => void;
}

const NAV_ITEMS: Array<{
  id: AdminRoute;
  label: string;
  icon: React.FC<{ className?: string }>;
}> = [
  { id: 'dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { id: 'menu-harian', label: 'Menu Harian', icon: Utensils },
  { id: 'pilihan-menu', label: 'Pilihan Menu', icon: ClipboardCheck },
  { id: 'riwayat', label: 'Riwayat', icon: History },
  { id: 'analisis-ai', label: 'Analisis AI', icon: Sparkles },
  { id: 'pengaturan', label: 'Pengaturan', icon: Settings },
];

export const AdminShell: React.FC<AdminShellProps> = ({
  user,
  onUserUpdated,
  onLogout,
  onNotify,
}) => {
  const [route, setRoute] = useState<AdminRoute>('dashboard');
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [loadingSummary, setLoadingSummary] = useState(true);
  const [campusName, setCampusName] = useState('Institut Teknologi Del');
  const [refreshSignal, setRefreshSignal] = useState(0);

  const [menuModalOpen, setMenuModalOpen] = useState(false);
  const [editingMenu, setEditingMenu] = useState<Partial<MenuItem> | null>(null);

  const [notifOpen, setNotifOpen] = useState(false);
  const [accountMenuOpen, setAccountMenuOpen] = useState(false);
  const notifRef = useRef<HTMLDivElement>(null);
  const accountRef = useRef<HTMLDivElement>(null);

  const loadDashboard = async () => {
    setLoadingSummary(true);
    try {
      const [sum, settingsRes] = await Promise.all([
        api.getDashboardSummary(),
        api.getSettings().catch(() => ({ settings: {} as Record<string, string> })),
      ]);
      setSummary(sum);
      if (settingsRes.settings['campus_name']) {
        setCampusName(settingsRes.settings['campus_name']);
      }
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal memuat dashboard.');
    } finally {
      setLoadingSummary(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, [refreshSignal]);

  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (notifRef.current && !notifRef.current.contains(e.target as Node)) {
        setNotifOpen(false);
      }
      if (accountRef.current && !accountRef.current.contains(e.target as Node)) {
        setAccountMenuOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const triggerRefresh = () => setRefreshSignal((c) => c + 1);

  const handleOpenAddMenu = () => {
    setEditingMenu(null);
    setMenuModalOpen(true);
  };

  const handleOpenEditMenu = (menu: Partial<MenuItem>) => {
    setEditingMenu(menu);
    setMenuModalOpen(true);
  };

  const handleSaveMenu = async (payload: {
    id?: number;
    namaMenu: string;
    deskripsi: string;
    kategori: string;
    harga: number;
    foto: string;
    statusKetersediaan: 'TERSEDIA' | 'HABIS';
  }) => {
    if (payload.id) {
      await api.updateMenu(payload.id, {
        namaMenu: payload.namaMenu,
        deskripsi: payload.deskripsi,
        kategori: payload.kategori,
        harga: payload.harga,
        foto: payload.foto,
        statusKetersediaan: payload.statusKetersediaan,
      });
      onNotify('success', `Menu "${payload.namaMenu}" berhasil diperbarui.`);
    } else {
      await api.createMenu({
        namaMenu: payload.namaMenu,
        deskripsi: payload.deskripsi,
        kategori: payload.kategori,
        harga: payload.harga,
        foto: payload.foto,
        statusKetersediaan: payload.statusKetersediaan,
        assignToDate: summary?.tanggal,
      });
      onNotify('success', `Menu "${payload.namaMenu}" berhasil ditambahkan ke menu hari ini.`);
    }
    triggerRefresh();
  };

  const handleDeleteMenu = async (menuId: number, menuName: string) => {
    try {
      await api.deleteMenu(menuId);
      onNotify('success', `Menu "${menuName}" berhasil dihapus.`);
      triggerRefresh();
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal menghapus menu.');
    }
  };

  const todayDisplay = summary?.tanggal
    ? formatDateIdLong(summary.tanggal)
    : formatDateIdLong(new Date().toISOString().slice(0, 10));

  const initials = user.nama
    .split(' ')
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();

  return (
    <div className="min-h-screen bg-[#F8FAFC] flex">
      {/* Mobile Backdrop */}
      {sidebarOpen && (
        <div
          className="fixed inset-0 z-40 bg-slate-900/50 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* Left Dark-Green Sidebar */}
      <aside
        className={`fixed lg:sticky top-0 left-0 z-50 h-screen w-[256px] shrink-0 bg-gradient-to-b from-[#064E3B] via-[#053E2F] to-[#022C22] text-white flex flex-col justify-between transition-transform duration-200 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'
        }`}
      >
        <div className="p-5 flex-1 flex flex-col min-h-0">
          {/* Sidebar Header Logo */}
          <div className="flex items-start justify-between gap-2 pb-5 border-b border-white/10">
            <div>
              <BrandLogo variant="light" size="md" />
              <p className="text-[11px] text-emerald-100/75 mt-2 leading-snug">
                Sistem Pencatatan Menu &amp; Pilihan Menu Harian
              </p>
            </div>
            <button
              type="button"
              onClick={() => setSidebarOpen(false)}
              aria-label="Tutup menu samping"
              className="lg:hidden p-1.5 rounded-lg text-emerald-100 hover:bg-white/10"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Nav Links */}
          <nav className="mt-5 space-y-1.5 flex-1 overflow-y-auto">
            {NAV_ITEMS.map((item) => {
              const Icon = item.icon;
              const active = route === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    setRoute(item.id);
                    setSidebarOpen(false);
                  }}
                  className={`w-full flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-all whitespace-nowrap ${
                    active
                      ? 'bg-gradient-to-r from-[#10B981] to-[#059669] text-white shadow-sm font-semibold'
                      : 'text-emerald-100/85 hover:bg-white/10 hover:text-white'
                  }`}
                >
                  <Icon className="w-4 h-4 shrink-0 text-white" />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </nav>

          {/* Campus Motif Card */}
          <div className="hidden sm:block relative mt-4 rounded-xl overflow-hidden border border-white/10 h-28 shrink-0">
            <img
              src="/src/assets/images/campus_hero_banner_1797083557168.jpg"
              alt="Gedung Kampus Institut Teknologi Del"
              referrerPolicy="no-referrer"
              className="w-full h-full object-cover opacity-55"
            />
            <div className="absolute inset-0 bg-gradient-to-t from-[#022C22] via-[#064E3B]/45 to-transparent flex items-end p-3">
              <p className="text-[11px] font-medium text-white/95 leading-snug">
                Kantin lebih teratur, kampus lebih nyaman
              </p>
            </div>
          </div>
        </div>

        {/* Bottom Admin Info */}
        <div className="p-4 border-t border-white/10 bg-black/15 flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-9 h-9 rounded-full bg-[#10B981] text-white font-display font-bold text-xs flex items-center justify-center shrink-0">
              {initials}
            </div>
            <div className="min-w-0">
              <p className="text-xs font-semibold text-white truncate">{user.nama}</p>
              <p className="text-[11px] text-emerald-200/80 truncate">{user.email}</p>
            </div>
          </div>
          <button
            type="button"
            onClick={onLogout}
            aria-label="Keluar akun"
            title="Keluar"
            className="p-2 rounded-lg text-emerald-100/80 hover:text-white hover:bg-white/10 transition-colors shrink-0"
          >
            <LogOut className="w-4 h-4" />
          </button>
        </div>
      </aside>

      {/* Main Column */}
      <div className="flex-1 min-w-0 flex flex-col">
        {/* Top Bar */}
        <header className="sticky top-0 z-30 bg-white/95 backdrop-blur-sm border-b border-slate-200/80 px-4 sm:px-8 h-16 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              aria-label="Buka navigasi"
              className="lg:hidden p-2 rounded-xl text-slate-600 hover:bg-slate-100"
            >
              <MenuIcon className="w-5 h-5" />
            </button>
            <span className="font-display font-bold text-sm sm:text-base text-slate-900 truncate">
              {campusName}
            </span>
          </div>

          <div className="flex items-center gap-3 sm:gap-5 shrink-0">
            <div className="hidden md:flex items-center gap-2 text-xs font-medium text-slate-600">
              <Calendar className="w-4 h-4 text-slate-400" />
              <span>{todayDisplay}</span>
            </div>

            {/* Notification Popover */}
            <div className="relative" ref={notifRef}>
              <button
                type="button"
                onClick={() => setNotifOpen((v) => !v)}
                aria-label="Notifikasi pilihan terbaru"
                className="relative p-2 rounded-xl text-slate-600 hover:bg-slate-100 transition-colors"
              >
                <Bell className="w-5 h-5" />
              </button>

              {notifOpen && (
                <div className="absolute right-0 mt-2 w-80 bg-white rounded-2xl border border-slate-200 shadow-lg p-4 z-40">
                  <div className="flex items-center justify-between pb-2.5 border-b border-slate-100">
                    <span className="font-display font-bold text-sm text-slate-900">
                      Aktivitas Hari Ini
                    </span>
                    <span className="text-[11px] font-medium text-emerald-700">
                      {summary?.period.status === 'OPEN' ? 'Periode Dibuka' : 'Periode Ditutup'}
                    </span>
                  </div>
                  <div className="mt-2.5 space-y-2.5 max-h-64 overflow-y-auto">
                    {(summary?.recentSelections ?? []).slice(0, 4).map((sel) => (
                      <div key={sel.id} className="text-xs flex items-start justify-between gap-2">
                        <div>
                          <p className="font-semibold text-slate-800">{sel.studentName}</p>
                          <p className="text-slate-500">Memilih {sel.namaMenu}</p>
                        </div>
                        <span className="font-mono text-[11px] text-slate-400 tabular-nums shrink-0">
                          {formatTimeWib(sel.updatedAt)}
                        </span>
                      </div>
                    ))}
                    {(summary?.recentSelections ?? []).length === 0 && (
                      <p className="text-xs text-slate-500 py-3 text-center">
                        Belum ada aktivitas hari ini.
                      </p>
                    )}
                  </div>
                </div>
              )}
            </div>

            {/* Account Dropdown */}
            <div className="relative" ref={accountRef}>
              <button
                type="button"
                onClick={() => setAccountMenuOpen((v) => !v)}
                className="flex items-center gap-2 pl-1.5 pr-2.5 py-1 rounded-xl hover:bg-slate-100 transition-colors"
              >
                <div className="w-8 h-8 rounded-full bg-[#064E3B] text-white font-display font-bold text-xs flex items-center justify-center">
                  {initials}
                </div>
                <ChevronDown className="w-4 h-4 text-slate-500" />
              </button>

              {accountMenuOpen && (
                <div className="absolute right-0 mt-2 w-56 bg-white rounded-2xl border border-slate-200 shadow-lg py-2 z-40">
                  <div className="px-4 py-2 border-b border-slate-100">
                    <p className="text-xs font-bold text-slate-900 truncate">{user.nama}</p>
                    <p className="text-[11px] text-slate-500 truncate">{user.email}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      setRoute('pengaturan');
                      setAccountMenuOpen(false);
                    }}
                    className="w-full text-left px-4 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 flex items-center gap-2"
                  >
                    <Settings className="w-3.5 h-3.5" />
                    Pengaturan Akun
                  </button>
                  <button
                    type="button"
                    onClick={onLogout}
                    className="w-full text-left px-4 py-2 text-xs font-semibold text-red-600 hover:bg-red-50 flex items-center gap-2"
                  >
                    <LogOut className="w-3.5 h-3.5" />
                    Keluar
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        {/* Page Viewport */}
        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-[1440px] w-full mx-auto">
          {route === 'dashboard' && (
            <DashboardPage
              adminName={user.nama}
              summary={summary}
              loading={loadingSummary}
              onNavigate={setRoute}
              onOpenAddMenu={handleOpenAddMenu}
              onOpenEditMenu={handleOpenEditMenu}
              onDeleteMenu={handleDeleteMenu}
            />
          )}

          {route === 'menu-harian' && (
            <MenuHarianPage
              todayDate={summary?.tanggal || new Date().toISOString().slice(0, 10)}
              onOpenAddMenu={handleOpenAddMenu}
              onOpenEditMenu={handleOpenEditMenu}
              onDeleteMenu={handleDeleteMenu}
              onNotify={onNotify}
              refreshSignal={refreshSignal}
            />
          )}

          {route === 'pilihan-menu' && (
            <PilihanMenuPage
              todayDate={summary?.tanggal || new Date().toISOString().slice(0, 10)}
              onNotify={onNotify}
              onDataChanged={triggerRefresh}
            />
          )}

          {route === 'riwayat' && <RiwayatPage onNotify={onNotify} />}

          {route === 'analisis-ai' && <AIInsightsPage onNotify={onNotify} />}

          {route === 'pengaturan' && (
            <SettingsPage
              user={user}
              onUserUpdated={onUserUpdated}
              onLogout={onLogout}
              onNotify={onNotify}
            />
          )}
        </main>
      </div>

      {/* Shared Add/Edit Menu Modal */}
      <MenuFormModal
        open={menuModalOpen}
        initialMenu={editingMenu}
        onClose={() => setMenuModalOpen(false)}
        onSave={handleSaveMenu}
      />
    </div>
  );
};
