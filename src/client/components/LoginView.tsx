import React, { useEffect, useState } from 'react';
import { AlertCircle, Eye, EyeOff, Lock, LogIn, UserPlus } from 'lucide-react';
import { api } from '../api.ts';
import type { AuthSessionUser } from '../types.ts';
import { BrandLogo } from './BrandLogo.tsx';

interface LoginViewProps {
  onAuthenticated: (user: AuthSessionUser) => void;
}

export const LoginView: React.FC<LoginViewProps> = ({ onAuthenticated }) => {
  const [tab, setTab] = useState<'login' | 'register'>('login');
  const [passcodeConfigured, setPasscodeConfigured] = useState(false);

  // Login state
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  // Register state
  const [regNama, setRegNama] = useState('');
  const [regUsername, setRegUsername] = useState('');
  const [regEmail, setRegEmail] = useState('');
  const [regPassword, setRegPassword] = useState('');
  const [regConfirmPassword, setRegConfirmPassword] = useState('');
  const [regPasscode, setRegPasscode] = useState('');
  const [showRegPassword, setShowRegPassword] = useState(false);

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .getBootstrapStatus()
      .then((res) => setPasscodeConfigured(res.passcodeConfigured))
      .catch(() => {});
  }, []);

  const handleLoginSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const user = await api.loginWithCredentials(identifier, password);
      onAuthenticated(user);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Login gagal. Periksa kembali username dan password Anda.',
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleRegisterSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (regPassword !== regConfirmPassword) {
      setError('Konfirmasi password tidak sama dengan password.');
      return;
    }
    setSubmitting(true);
    try {
      const user = await api.registerAccount({
        nama: regNama,
        username: regUsername,
        email: regEmail,
        password: regPassword,
        passcode: passcodeConfigured ? regPasscode : undefined,
      });
      onAuthenticated(user);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Pendaftaran akun gagal.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F8FAFC] flex flex-col lg:flex-row">
      {/* Left Brand Panel */}
      <div className="relative lg:w-[46%] bg-gradient-to-br from-[#064E3B] via-[#043D2E] to-[#022C22] text-white p-8 sm:p-12 flex flex-col justify-between overflow-hidden min-h-[260px] lg:min-h-screen">
        <img
          src="/src/assets/images/campus_hero_banner_1797083557168.jpg"
          alt="Kampus Institut Teknologi Del"
          referrerPolicy="no-referrer"
          className="absolute inset-0 w-full h-full object-cover opacity-20 mix-blend-luminosity pointer-events-none"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-[#022C22] via-[#064E3B]/75 to-[#064E3B]/90 pointer-events-none" />

        <div className="relative z-10">
          <BrandLogo variant="light" size="lg" />
          <p className="mt-2 text-emerald-100/80 text-sm">
            Sistem Pencatatan Menu &amp; Pilihan Menu Harian
          </p>
        </div>

        <div className="relative z-10 my-8 lg:my-0 max-w-md">
          <p className="text-xs font-medium tracking-wide text-emerald-300 mb-3">
            Institut Teknologi Del · Sitoluama
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-bold leading-tight text-white [text-wrap:balance]">
            Kantin lebih teratur, kampus lebih nyaman.
          </h1>
          <p className="mt-4 text-emerald-100/85 text-sm sm:text-base leading-relaxed">
            Catat ketersediaan hidangan setiap hari, pantau pilihan mahasiswa secara real-time,
            dan optimalkan porsi kantin dengan analitik cerdas.
          </p>
        </div>

        <div className="relative z-10 flex flex-wrap items-center gap-x-6 gap-y-2 text-xs text-emerald-100/75 border-t border-white/10 pt-5">
          <span>Dashboard Pengelola Kantin</span>
          <span aria-hidden="true">·</span>
          <span>Data tersimpan di PostgreSQL</span>
        </div>
      </div>

      {/* Right Auth Form Panel */}
      <div className="flex-1 flex items-center justify-center p-6 sm:p-10 lg:p-14">
        <div className="w-full max-w-md bg-white rounded-2xl border border-slate-200/90 shadow-sm p-6 sm:p-8">
          <div className="mb-5">
            <h2 className="font-display text-2xl font-bold text-slate-900">
              {tab === 'login' ? 'Masuk ke KantinCheck' : 'Daftar Akun Baru'}
            </h2>
            <p className="text-sm text-slate-500 mt-1">
              {tab === 'login'
                ? 'Masukkan username dan password akun pengelola kantin Anda.'
                : 'Buat akun baru untuk mengelola menu dan memantau pilihan kantin.'}
            </p>
          </div>

          {/* Login / Daftar Akun Tabs */}
          <div className="flex items-center gap-1 p-1 bg-slate-100 rounded-xl mb-5">
            <button
              type="button"
              onClick={() => {
                setTab('login');
                setError(null);
              }}
              className={`flex-1 flex items-center justify-center gap-2 py-2 px-3 rounded-lg text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
                tab === 'login'
                  ? 'bg-white text-[#064E3B] shadow-sm'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <LogIn className="w-3.5 h-3.5" />
              Masuk
            </button>
            <button
              type="button"
              onClick={() => {
                setTab('register');
                setError(null);
              }}
              className={`flex-1 flex items-center justify-center gap-2 py-2 px-3 rounded-lg text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
                tab === 'register'
                  ? 'bg-white text-[#064E3B] shadow-sm'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <UserPlus className="w-3.5 h-3.5" />
              Daftar Akun
            </button>
          </div>

          {error && (
            <div
              role="alert"
              className="mb-5 p-3.5 rounded-xl bg-red-50 border border-red-200 text-red-700 text-xs flex items-start gap-2.5"
            >
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}

          {tab === 'login' ? (
            <form onSubmit={handleLoginSubmit} className="space-y-4">
              <div>
                <label
                  htmlFor="login-identifier"
                  className="block text-xs font-semibold text-slate-700 mb-1.5"
                >
                  Username atau Email
                </label>
                <input
                  id="login-identifier"
                  type="text"
                  required
                  autoComplete="username"
                  value={identifier}
                  onChange={(e) => setIdentifier(e.target.value)}
                  placeholder="admin"
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 bg-white text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
                />
              </div>

              <div>
                <label
                  htmlFor="login-password"
                  className="block text-xs font-semibold text-slate-700 mb-1.5"
                >
                  Password
                </label>
                <div className="relative">
                  <input
                    id="login-password"
                    type={showPassword ? 'text' : 'password'}
                    required
                    autoComplete="current-password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="Masukkan password"
                    className="w-full pl-3.5 pr-11 py-2.5 rounded-xl border border-slate-200 bg-white text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((v) => !v)}
                    aria-label={showPassword ? 'Sembunyikan password' : 'Perlihatkan password'}
                    className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1.5 text-slate-400 hover:text-slate-700 rounded-lg"
                  >
                    {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                  </button>
                </div>
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="w-full py-2.5 px-4 rounded-xl bg-[#064E3B] hover:bg-[#053f30] disabled:opacity-60 text-white text-sm font-semibold transition-colors flex items-center justify-center gap-2 mt-2"
              >
                <Lock className="w-4 h-4" />
                {submitting ? 'Memverifikasi...' : 'Masuk'}
              </button>
            </form>
          ) : (
            <form onSubmit={handleRegisterSubmit} className="space-y-3.5">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Nama Lengkap
                </label>
                <input
                  type="text"
                  required
                  value={regNama}
                  onChange={(e) => setRegNama(e.target.value)}
                  placeholder="Nama pengelola kantin"
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">
                    Username
                  </label>
                  <input
                    type="text"
                    required
                    minLength={3}
                    value={regUsername}
                    onChange={(e) => setRegUsername(e.target.value)}
                    placeholder="staf_kantin"
                    className="w-full px-3 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">
                    Email
                  </label>
                  <input
                    type="email"
                    required
                    value={regEmail}
                    onChange={(e) => setRegEmail(e.target.value)}
                    placeholder="nama@itdel.ac.id"
                    className="w-full px-3 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Password (min. 6 karakter)
                </label>
                <div className="relative">
                  <input
                    type={showRegPassword ? 'text' : 'password'}
                    required
                    minLength={6}
                    value={regPassword}
                    onChange={(e) => setRegPassword(e.target.value)}
                    placeholder="Buat password akun"
                    className="w-full pl-3.5 pr-11 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
                  />
                  <button
                    type="button"
                    onClick={() => setShowRegPassword((v) => !v)}
                    aria-label={showRegPassword ? 'Sembunyikan password' : 'Perlihatkan password'}
                    className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1.5 text-slate-400 hover:text-slate-700 rounded-lg"
                  >
                    {showRegPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                  </button>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Konfirmasi Password
                </label>
                <input
                  type={showRegPassword ? 'text' : 'password'}
                  required
                  minLength={6}
                  value={regConfirmPassword}
                  onChange={(e) => setRegConfirmPassword(e.target.value)}
                  placeholder="Ulangi password"
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
                />
              </div>

              {passcodeConfigured && (
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">
                    Kode Akses Admin Server
                  </label>
                  <input
                    type="password"
                    required
                    value={regPasscode}
                    onChange={(e) => setRegPasscode(e.target.value)}
                    placeholder="Masukkan ADMIN_PASSCODE"
                    className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
                  />
                </div>
              )}

              <button
                type="submit"
                disabled={submitting}
                className="w-full py-2.5 px-4 rounded-xl bg-[#10B981] hover:bg-[#059669] disabled:opacity-60 text-white text-sm font-semibold transition-colors flex items-center justify-center gap-2 mt-1"
              >
                <UserPlus className="w-4 h-4" />
                {submitting ? 'Mendaftarkan...' : 'Daftar Akun & Masuk'}
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
