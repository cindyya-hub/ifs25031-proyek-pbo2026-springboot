import type {
  AIAnalysisInput,
  AIAnalysisResult,
  DailyMenuEntity,
  DailyMenuWithDetails,
  MenuEntity,
  MenuSelectionEntity,
  SelectionPeriodEntity,
  SelectionRecordDetail,
  StudentEntity,
  UserEntity,
} from './entities.ts';

export interface IRepository<T, ID> {
  findById(id: ID): Promise<T | null>;
  findAll(): Promise<T[]>;
  save(entity: Omit<T, 'id' | 'createdAt' | 'updatedAt'>): Promise<T>;
  update(id: ID, partial: Partial<T>): Promise<T>;
  delete(id: ID): Promise<void>;
}

export interface IUserRepository extends IRepository<UserEntity, number> {
  findByEmailOrUsername(identifier: string): Promise<UserEntity | null>;
  findByUid(uid: string): Promise<UserEntity | null>;
  countByRole(role: 'ADMIN' | 'STUDENT'): Promise<number>;
  upsertGoogleUser(params: {
    uid: string;
    email: string;
    nama: string;
    username: string;
    role: 'ADMIN' | 'STUDENT';
  }): Promise<UserEntity>;
}

export interface IStudentRepository extends IRepository<StudentEntity, number> {
  findByUserId(userId: number): Promise<StudentEntity | null>;
  findByNim(nim: string): Promise<StudentEntity | null>;
  countAll(): Promise<number>;
}

export interface IMenuRepository extends IRepository<MenuEntity, number> {}

export interface IDailyMenuRepository extends IRepository<DailyMenuEntity, number> {
  findByDateWithDetails(tanggal: string): Promise<DailyMenuWithDetails[]>;
  findByMenuAndDate(menuId: number, tanggal: string): Promise<DailyMenuEntity | null>;
  upsertDailyMenu(
    menuId: number,
    tanggal: string,
    status: 'AKTIF' | 'NONAKTIF',
  ): Promise<DailyMenuEntity>;
}

export interface ISelectionPeriodRepository {
  findByDate(tanggal: string): Promise<SelectionPeriodEntity | null>;
  upsertPeriod(params: {
    tanggal: string;
    waktuMulai: string;
    waktuSelesai: string;
    status: 'OPEN' | 'CLOSED';
  }): Promise<SelectionPeriodEntity>;
}

export interface IMenuSelectionRepository extends IRepository<MenuSelectionEntity, number> {
  findByStudentAndDate(studentId: number, tanggal: string): Promise<MenuSelectionEntity | null>;
  findDetailsByDate(tanggal: string): Promise<SelectionRecordDetail[]>;
  findDetailsByStudent(studentId: number): Promise<SelectionRecordDetail[]>;
  findDetailsRange(params: {
    startDate?: string;
    endDate?: string;
    menuId?: number;
    search?: string;
  }): Promise<SelectionRecordDetail[]>;
  upsertSelection(params: {
    studentId: number;
    dailyMenuId: number;
    tanggal: string;
  }): Promise<MenuSelectionEntity>;
  countByDate(tanggal: string): Promise<number>;
  getDailyCountsInRange(startDate: string, endDate: string): Promise<
    Array<{
      tanggal: string;
      menuId: number;
      namaMenu: string;
      count: number;
    }>
  >;
}

export interface ISystemSettingsRepository {
  getAll(): Promise<Record<string, string>>;
  setMany(entries: Record<string, string>): Promise<Record<string, string>>;
}

export interface IAIAnalyzerPort {
  analyzeMenuTrends(input: AIAnalysisInput): Promise<AIAnalysisResult>;
}
