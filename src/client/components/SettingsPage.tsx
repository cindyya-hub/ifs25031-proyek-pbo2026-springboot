import React, { useEffect, useState } from 'react';
import { KeyRound, LogOut, Save, Settings, Shield, User } from 'lucide-react';
import { api } from '../api.ts';
import type { AuthSessionUser } from '../types.ts';

interface SettingsPageProps {
  user: AuthSessionUser;
  onUserUpdated: (user: AuthSessionUser) => void;
  onLogout: () => void;
  onNotify: (type: 'success' | 'error', message: string) => void;
}

export const SettingsPage: React.FC<SettingsPageProps> = ({
  user,
  onUserUpdated,
  onLogout,
  onNotify,
}) => {
  const [nama, setNama] = useState(user.nama);
  const [prodi, setProdi] = useState(user.prodi ?? 'Informatika');
  const [savingProfile, setSavingProfile] = useState(false);

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [savingPassword, setSavingPassword] = useState(false);

  const [campusName, setCampusName] = useState('Institut Teknologi Del');
  const [defaultStart, setDefaultStart] = useState('06:00');
  const [defaultEnd, setDefaultEnd] = useState('22:00');
  const [slogan, setSlogan] = useState('Kantin lebih teratur, kampus lebih nyaman');
  const [savingSystem, setSavingSystem] = useState(false);

  useEffect(() => {
    setNama(user.nama);
    if (user.prodi) setProdi(user.prodi);
  }, [user]);

  useEffect(() => {
    if (user.role !== 'ADMIN') return;
    api
      .getSettings()
      .then((res) => {
        if (res.settings['campus_name']) setCampusName(res.settings['campus_name']);
        if (res.settings['default_waktu_mulai']) setDefaultStart(res.settings['default_waktu_mulai']);
        if (res.settings['default_waktu_selesai']) setDefaultEnd(res.settings['default_waktu_selesai']);
        if (res.settings['canteen_slogan']) setSlogan(res.settings['canteen_slogan']);
      })
      .catch(() => {});
  }, [user.role]);

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingProfile(true);
    try {
      const res = await api.updateProfile({
        nama,
        prodi: user.role === 'STUDENT' ? prodi : undefined,
      });
      onUserUpdated(res.user);
      onNotify('success', 'Profil akun berhasil diperbarui.');
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal memperbarui profil.');
    } finally {
      setSavingProfile(false);
    }
  };

  const handleSavePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingPassword(true);
    try {
      await api.changePassword({
        currentPassword: currentPassword || undefined,
        newPassword,
      });
      setCurrentPassword('');
      setNewPassword('');
      onNotify('success', 'Password berhasil diperbarui.');
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal mengubah password.');
    } finally {
      setSavingPassword(false);
    }
  };

  const handleSaveSystem = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingSystem(true);
    try {
      await api.updateSettings({
        campus_name: campusName,
        default_waktu_mulai: defaultStart,
        default_waktu_selesai: defaultEnd,
        canteen_slogan: slogan,
      });
      onNotify('success', 'Pengaturan sistem kantin berhasil disimpan.');
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal menyimpan pengaturan.');
    } finally {
      setSavingSystem(false);
    }
  };

  return (
    <div className="space-y-5 max-w-4xl">
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 sm:p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">Pengaturan</h1>
          <p className="text-sm text-slate-500 mt-1">
            Kelola informasi profil, keamanan akun, dan preferensi sistem KantinCheck.
          </p>
        </div>

        <button
          type="button"
          onClick={onLogout}
          className="inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl border border-red-200 bg-red-50 hover:bg-red-100 text-red-700 text-sm font-semibold transition-colors whitespace-nowrap shrink-0"
        >
          <LogOut className="w-4 h-4" />
          Keluar Akun
        </button>
      </div>

      {/* Account Info & Profile */}
      <form
        onSubmit={handleSaveProfile}
        className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-6 space-y-4"
      >
        <div className="flex items-center gap-2.5 border-b border-slate-100 pb-3">
          <User className="w-5 h-5 text-[#064E3B]" />
          <h2 className="font-display text-lg font-bold text-slate-900">
            Informasi Akun &amp; Profil
          </h2>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-sm">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">
              Nama Lengkap
            </label>
            <input
              type="text"
              required
              value={nama}
              onChange={(e) => setNama(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 focus:outline-none focus:border-[#10B981]"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">
              Email
            </label>
            <input
              type="email"
              disabled
              value={user.email}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 bg-slate-50 text-slate-500"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">
              Username
            </label>
            <input
              type="text"
              disabled
              value={user.username}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 bg-slate-50 text-slate-500 font-mono"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">
              Peran Pengguna
            </label>
            <input
              type="text"
              disabled
              value={user.role === 'ADMIN' ? 'Administrator Kantin' : `Mahasiswa (${user.nim ?? '-'})`}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 bg-slate-50 text-slate-500"
            />
          </div>

          {user.role === 'STUDENT' && (
            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                Program Studi
              </label>
              <select
                value={prodi}
                onChange={(e) => setProdi(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 bg-white focus:outline-none focus:border-[#10B981]"
              >
                <option value="Informatika">Informatika</option>
                <option value="Sistem Informasi">Sistem Informasi</option>
                <option value="Teknik Elektro">Teknik Elektro</option>
                <option value="Manajemen Rekayasa">Manajemen Rekayasa</option>
                <option value="Teknologi Informasi">Teknologi Informasi</option>
                <option value="Teknik Bioproses">Teknik Bioproses</option>
              </select>
            </div>
          )}
        </div>

        <div className="flex justify-end pt-2">
          <button
            type="submit"
            disabled={savingProfile}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-[#064E3B] hover:bg-[#053f30] disabled:opacity-60 text-white text-xs font-semibold transition-colors"
          >
            <Save className="w-4 h-4" />
            {savingProfile ? 'Menyimpan...' : 'Simpan Profil'}
          </button>
        </div>
      </form>

      {/* Security / Password */}
      <form
        onSubmit={handleSavePassword}
        className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-6 space-y-4"
      >
        <div className="flex items-center gap-2.5 border-b border-slate-100 pb-3">
          <Shield className="w-5 h-5 text-[#064E3B]" />
          <h2 className="font-display text-lg font-bold text-slate-900">Keamanan Akun</h2>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-sm">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">
              Password Saat Ini
            </label>
            <input
              type="password"
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              placeholder="Kosongkan jika login via Google"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 focus:outline-none focus:border-[#10B981]"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">
              Password Baru (min. 6 karakter)
            </label>
            <input
              type="password"
              required
              minLength={6}
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              placeholder="Password baru Anda"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 focus:outline-none focus:border-[#10B981]"
            />
          </div>
        </div>

        <div className="flex justify-end pt-2">
          <button
            type="submit"
            disabled={savingPassword}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-xl border border-slate-200 bg-white hover:bg-slate-50 text-slate-800 text-xs font-semibold transition-colors"
          >
            <KeyRound className="w-4 h-4 text-[#064E3B]" />
            {savingPassword ? 'Memperbarui...' : 'Ubah Password'}
          </button>
        </div>
      </form>

      {/* Admin System Settings */}
      {user.role === 'ADMIN' && (
        <form
          onSubmit={handleSaveSystem}
          className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-6 space-y-4"
        >
          <div className="flex items-center gap-2.5 border-b border-slate-100 pb-3">
            <Settings className="w-5 h-5 text-[#064E3B]" />
            <h2 className="font-display text-lg font-bold text-slate-900">
              Pengaturan Sistem Kantin
            </h2>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-sm">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                Nama Institusi / Kampus
              </label>
              <input
                type="text"
                value={campusName}
                onChange={(e) => setCampusName(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 focus:outline-none focus:border-[#10B981]"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                Slogan Kantin
              </label>
              <input
                type="text"
                value={slogan}
                onChange={(e) => setSlogan(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 focus:outline-none focus:border-[#10B981]"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                Jam Buka Default Pemilihan
              </label>
              <input
                type="time"
                value={defaultStart}
                onChange={(e) => setDefaultStart(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 font-mono focus:outline-none focus:border-[#10B981]"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                Jam Tutup Default Pemilihan
              </label>
              <input
                type="time"
                value={defaultEnd}
                onChange={(e) => setDefaultEnd(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 font-mono focus:outline-none focus:border-[#10B981]"
              />
            </div>
          </div>

          <div className="flex justify-end pt-2">
            <button
              type="submit"
              disabled={savingSystem}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-[#10B981] hover:bg-[#059669] disabled:opacity-60 text-white text-xs font-semibold transition-colors"
            >
              <Save className="w-4 h-4" />
              {savingSystem ? 'Menyimpan...' : 'Simpan Pengaturan Sistem'}
            </button>
          </div>
        </form>
      )}
    </div>
  );
};
