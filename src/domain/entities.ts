export type UserRole = 'ADMIN' | 'STUDENT';
export type AvailabilityStatus = 'TERSEDIA' | 'HABIS';
export type DailyMenuStatus = 'AKTIF' | 'NONAKTIF';
export type PeriodStatus = 'OPEN' | 'CLOSED';

export interface UserEntity {
  id: number;
  uid: string | null;
  nama: string;
  username: string;
  email: string;
  passwordHash: string | null;
  role: UserRole;
  createdAt: Date;
}

export interface StudentEntity {
  id: number;
  userId: number;
  nim: string;
  nama: string;
  prodi: string;
  createdAt: Date;
}

export interface MenuEntity {
  id: number;
  namaMenu: string;
  deskripsi: string;
  kategori: string;
  harga: number;
  foto: string;
  statusKetersediaan: AvailabilityStatus;
  createdAt: Date;
}

export interface DailyMenuEntity {
  id: number;
  menuId: number;
  tanggal: string;
  status: DailyMenuStatus;
}

export interface DailyMenuWithDetails {
  dailyMenuId: number;
  menuId: number;
  tanggal: string;
  dailyStatus: DailyMenuStatus;
  namaMenu: string;
  deskripsi: string;
  kategori: string;
  harga: number;
  foto: string;
  statusKetersediaan: AvailabilityStatus;
  selectionCount: number;
}

export interface SelectionPeriodEntity {
  id: number;
  tanggal: string;
  waktuMulai: string;
  waktuSelesai: string;
  status: PeriodStatus;
  updatedAt: Date;
}

export interface MenuSelectionEntity {
  id: number;
  studentId: number;
  dailyMenuId: number;
  tanggal: string;
  status: string;
  createdAt: Date;
  updatedAt: Date;
}

export interface SelectionRecordDetail {
  id: number;
  studentId: number;
  nim: string;
  studentName: string;
  prodi: string;
  dailyMenuId: number;
  menuId: number;
  namaMenu: string;
  harga: number;
  foto: string;
  tanggal: string;
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface MenuDistributionItem {
  menuId: number;
  namaMenu: string;
  count: number;
  percentage: number;
  color: string;
}

export interface DailyTrendItem {
  tanggal: string;
  hari: string;
  count: number;
  topMenu: string;
  deltaFromPrev: number;
}

export interface DashboardSummary {
  tanggal: string;
  stats: {
    menuAktif: number;
    pilihanHariIni: number;
    pilihanDeltaPercent: number;
    belumMemilih: number;
    belumMemilihDeltaPercent: number;
    totalMahasiswa: number;
    menuTerpopuler: string;
    menuTerpopulerCount: number;
  };
  period: SelectionPeriodEntity;
  todayMenus: DailyMenuWithDetails[];
  distribution: MenuDistributionItem[];
  recentSelections: SelectionRecordDetail[];
  weeklyTrend: DailyTrendItem[];
}

export interface AIAnalysisInput {
  tanggal: string;
  totalStudents: number;
  todaySelections: number;
  menus: Array<{
    namaMenu: string;
    kategori: string;
    harga: number;
    statusKetersediaan: AvailabilityStatus;
    todayCount: number;
    sevenDayCount: number;
  }>;
  weeklyTrend: DailyTrendItem[];
}

export interface AIAnalysisResult {
  source: 'gemini' | 'statistical-fallback';
  model: string;
  generatedAt: string;
  warning?: string;
  ringkasanEksekutif: string;
  menuPalingDiminati: string;
  perbandinganPopularitas: string[];
  polaPerubahanMinat: string[];
  rekomendasiMenu: Array<{
    judul: string;
    alasan: string;
    prioritas: 'Tinggi' | 'Sedang';
  }>;
}

export interface AuthSessionUser {
  id: number;
  nama: string;
  username: string;
  email: string;
  role: UserRole;
  studentId: number | null;
  nim: string | null;
  prodi: string | null;
}
