import { auth, signInWithGooglePopup, signOutFirebase } from '../lib/firebase.ts';
import type {
  AIAnalysisResult,
  AuthSessionUser,
  AvailabilityStatus,
  DailyMenuStatus,
  DailyMenuWithDetails,
  DashboardSummary,
  MenuItem,
  PeriodStatus,
  SelectionPeriod,
  SelectionRecordDetail,
  UnselectedStudent,
} from './types.ts';

// Keep auth token in JS memory only (never localStorage/sessionStorage)
let inMemoryBearerToken: string | null = null;
let tokenMode: 'session' | 'firebase' | null = null;

export function setInMemoryAuthToken(token: string | null, mode: 'session' | 'firebase' | null) {
  inMemoryBearerToken = token;
  tokenMode = mode;
}

export function clearClientSession() {
  inMemoryBearerToken = null;
  tokenMode = null;
  signOutFirebase().catch(() => {});
}

async function getBearerHeader(): Promise<string | null> {
  if (tokenMode === 'firebase' && auth.currentUser) {
    return await auth.currentUser.getIdToken();
  }
  return inMemoryBearerToken;
}

async function requestJson<T>(url: string, init: RequestInit = {}, includeAuth = true): Promise<T> {
  const headers = new Headers(init.headers);
  if (typeof init.body === 'string' && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  if (includeAuth) {
    const token = await getBearerHeader();
    if (token) {
      headers.set('Authorization', `Bearer ${token}`);
    }
  }

  const res = await fetch(url, { ...init, headers });
  const data = (await res.json().catch(() => ({}))) as T & { error?: string };
  if (!res.ok) {
    throw new Error(data.error || `Permintaan gagal (${res.status})`);
  }
  return data;
}

export const api = {
  getBootstrapStatus: () =>
    requestJson<{ hasAdmin: boolean; passcodeConfigured: boolean }>(
      '/api/auth/bootstrap-status',
      {},
      false,
    ),

  claimInitialAdmin: async (payload: {
    nama: string;
    username: string;
    email: string;
    password: string;
    passcode?: string;
  }) => {
    const res = await requestJson<{ token: string; user: AuthSessionUser }>(
      '/api/auth/claim-admin',
      { method: 'POST', body: JSON.stringify(payload) },
      false,
    );
    setInMemoryAuthToken(res.token, 'session');
    return res.user;
  },

  registerAccount: async (payload: {
    nama: string;
    username: string;
    email: string;
    password: string;
    passcode?: string;
  }) => {
    const res = await requestJson<{ token: string; user: AuthSessionUser }>(
      '/api/auth/register',
      { method: 'POST', body: JSON.stringify(payload) },
      false,
    );
    setInMemoryAuthToken(res.token, 'session');
    return res.user;
  },

  registerStudent: async (payload: {
    nama: string;
    nim: string;
    prodi: string;
    username: string;
    email: string;
    password: string;
  }) => {
    const res = await requestJson<{ token: string; user: AuthSessionUser }>(
      '/api/auth/register-student',
      { method: 'POST', body: JSON.stringify(payload) },
      false,
    );
    setInMemoryAuthToken(res.token, 'session');
    return res.user;
  },

  loginWithCredentials: async (identifier: string, password: string) => {
    const res = await requestJson<{ token: string; user: AuthSessionUser }>(
      '/api/auth/login',
      { method: 'POST', body: JSON.stringify({ identifier, password }) },
      false,
    );
    setInMemoryAuthToken(res.token, 'session');
    return res.user;
  },

  loginWithGoogle: async (requestedRole?: 'ADMIN' | 'STUDENT') => {
    const cred = await signInWithGooglePopup();
    const idToken = await cred.user.getIdToken();
    setInMemoryAuthToken(idToken, 'firebase');
    const res = await requestJson<{ user: AuthSessionUser }>(
      '/api/auth/google',
      {
        method: 'POST',
        headers: { Authorization: `Bearer ${idToken}` },
        body: JSON.stringify({ requestedRole }),
      },
      false,
    );
    return res.user;
  },

  getMe: () => requestJson<{ user: AuthSessionUser }>('/api/auth/me'),

  updateProfile: (payload: { nama: string; prodi?: string }) =>
    requestJson<{ user: AuthSessionUser }>('/api/auth/profile', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  changePassword: (payload: { currentPassword?: string; newPassword: string }) =>
    requestJson<{ message: string }>('/api/auth/password', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  getDashboardSummary: (tanggal?: string) =>
    requestJson<DashboardSummary>(
      `/api/dashboard/summary${tanggal ? `?tanggal=${encodeURIComponent(tanggal)}` : ''}`,
    ),

  listMenus: () => requestJson<{ menus: MenuItem[] }>('/api/menus'),

  listDailyMenus: (tanggal?: string) =>
    requestJson<{ tanggal: string; dailyMenus: DailyMenuWithDetails[] }>(
      `/api/daily-menus${tanggal ? `?tanggal=${encodeURIComponent(tanggal)}` : ''}`,
    ),

  createMenu: (payload: {
    namaMenu: string;
    deskripsi: string;
    kategori: string;
    harga: number;
    foto: string;
    statusKetersediaan: AvailabilityStatus;
    assignToDate?: string;
  }) =>
    requestJson<{ menu: MenuItem }>('/api/menus', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  updateMenu: (
    id: number,
    payload: Partial<{
      namaMenu: string;
      deskripsi: string;
      kategori: string;
      harga: number;
      foto: string;
      statusKetersediaan: AvailabilityStatus;
    }>,
  ) =>
    requestJson<{ menu: MenuItem }>(`/api/menus/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  deleteMenu: (id: number) =>
    requestJson<{ deleted: boolean }>(`/api/menus/${id}`, {
      method: 'DELETE',
    }),

  setDailyMenuStatus: (payload: {
    menuId: number;
    tanggal: string;
    status: DailyMenuStatus;
  }) =>
    requestJson<{ updated: boolean }>('/api/daily-menus/status', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  getAdminSelections: (params: { tanggal?: string; search?: string }) => {
    const sp = new URLSearchParams();
    if (params.tanggal) sp.set('tanggal', params.tanggal);
    if (params.search) sp.set('search', params.search);
    return requestJson<{
      tanggal: string;
      period: SelectionPeriod;
      selected: SelectionRecordDetail[];
      unselectedStudents: UnselectedStudent[];
    }>(`/api/admin/selections?${sp.toString()}`);
  },

  updateSelectionPeriod: (payload: {
    tanggal: string;
    waktuMulai: string;
    waktuSelesai: string;
    status: PeriodStatus;
  }) =>
    requestJson<{ period: SelectionPeriod }>('/api/admin/selection-period', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  getHistory: (params: {
    startDate?: string;
    endDate?: string;
    menuId?: number;
    search?: string;
  }) => {
    const sp = new URLSearchParams();
    if (params.startDate) sp.set('startDate', params.startDate);
    if (params.endDate) sp.set('endDate', params.endDate);
    if (params.menuId) sp.set('menuId', String(params.menuId));
    if (params.search) sp.set('search', params.search);
    return requestJson<{ records: SelectionRecordDetail[] }>(
      `/api/admin/history?${sp.toString()}`,
    );
  },

  generateAIInsights: () =>
    requestJson<{ insights: AIAnalysisResult }>('/api/admin/ai-insights', {
      method: 'POST',
    }),

  getSettings: () =>
    requestJson<{ settings: Record<string, string> }>('/api/settings'),

  updateSettings: (settings: Record<string, string>) =>
    requestJson<{ settings: Record<string, string> }>('/api/settings', {
      method: 'PUT',
      body: JSON.stringify(settings),
    }),

  getStudentOverview: () =>
    requestJson<{
      today: string;
      period: SelectionPeriod;
      todaySelection: SelectionRecordDetail | null;
      history: SelectionRecordDetail[];
      dailyMenus: DailyMenuWithDetails[];
    }>('/api/student/overview'),

  selectStudentMenu: (dailyMenuId: number, tanggal: string) =>
    requestJson<{ selection: unknown }>('/api/student/select', {
      method: 'POST',
      body: JSON.stringify({ dailyMenuId, tanggal }),
    }),
};

export function formatRupiah(amount: number): string {
  return `Rp${amount.toLocaleString('id-ID')}`;
}

export function formatDateIdShort(dateStr: string): string {
  const [y, m, d] = dateStr.split('-').map(Number);
  if (!y || !m || !d) return dateStr;
  const months = [
    'Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun',
    'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des',
  ];
  return `${d} ${months[m - 1]} ${y}`;
}

export function formatDateIdLong(dateStr: string): string {
  const [y, m, d] = dateStr.split('-').map(Number);
  if (!y || !m || !d) return dateStr;
  const dt = new Date(Date.UTC(y, m - 1, d));
  const days = ['Minggu', 'Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu'];
  const months = [
    'Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni',
    'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember',
  ];
  return `${days[dt.getUTCDay()]}, ${d} ${months[m - 1]} ${y}`;
}

export function formatTimeWib(isoStr: string): string {
  const dt = new Date(isoStr);
  if (Number.isNaN(dt.getTime())) return '--:--';
  const wib = new Date(dt.getTime() + 7 * 60 * 60 * 1000);
  return wib.toISOString().slice(11, 16);
}
