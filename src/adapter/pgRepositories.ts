import { and, count, desc, eq, gte, lte, or, sql } from 'drizzle-orm';
import { db } from '../db/index.ts';
import {
  dailyMenus,
  menus,
  menuSelections,
  selectionPeriods,
  students,
  systemSettings,
  users,
} from '../db/schema.ts';
import type {
  AvailabilityStatus,
  DailyMenuEntity,
  DailyMenuStatus,
  DailyMenuWithDetails,
  MenuEntity,
  MenuSelectionEntity,
  PeriodStatus,
  SelectionPeriodEntity,
  SelectionRecordDetail,
  StudentEntity,
  UserEntity,
  UserRole,
} from '../domain/entities.ts';
import { EntityNotFoundException } from '../domain/exceptions.ts';
import type {
  IDailyMenuRepository,
  IMenuRepository,
  IMenuSelectionRepository,
  ISelectionPeriodRepository,
  IStudentRepository,
  ISystemSettingsRepository,
  IUserRepository,
} from '../domain/repositories.ts';

function wrapDbError(context: string, error: unknown): never {
  console.error(`Database error (${context}):`, error);
  throw new Error('Operasi database gagal. Silakan coba lagi beberapa saat.', {
    cause: error,
  });
}

export class PgUserRepository implements IUserRepository {
  async findById(id: number): Promise<UserEntity | null> {
    try {
      const rows = await db.select().from(users).where(eq(users.id, id)).limit(1);
      return rows[0] ? this.mapRow(rows[0]) : null;
    } catch (error) {
      wrapDbError('users.findById', error);
    }
  }

  async findAll(): Promise<UserEntity[]> {
    try {
      const rows = await db.select().from(users);
      return rows.map((r) => this.mapRow(r));
    } catch (error) {
      wrapDbError('users.findAll', error);
    }
  }

  async findByEmailOrUsername(identifier: string): Promise<UserEntity | null> {
    try {
      const normalized = identifier.trim().toLowerCase();
      const rows = await db
        .select()
        .from(users)
        .where(or(eq(users.email, normalized), eq(users.username, normalized)))
        .limit(1);
      return rows[0] ? this.mapRow(rows[0]) : null;
    } catch (error) {
      wrapDbError('users.findByEmailOrUsername', error);
    }
  }

  async findByUid(uid: string): Promise<UserEntity | null> {
    try {
      const rows = await db.select().from(users).where(eq(users.uid, uid)).limit(1);
      return rows[0] ? this.mapRow(rows[0]) : null;
    } catch (error) {
      wrapDbError('users.findByUid', error);
    }
  }

  async countByRole(role: UserRole): Promise<number> {
    try {
      const rows = await db
        .select({ total: count() })
        .from(users)
        .where(eq(users.role, role));
      return Number(rows[0]?.total ?? 0);
    } catch (error) {
      wrapDbError('users.countByRole', error);
    }
  }

  async save(entity: Omit<UserEntity, 'id' | 'createdAt'>): Promise<UserEntity> {
    try {
      const rows = await db
        .insert(users)
        .values({
          uid: entity.uid,
          nama: entity.nama,
          username: entity.username,
          email: entity.email,
          passwordHash: entity.passwordHash,
          role: entity.role,
        })
        .returning();
      return this.mapRow(rows[0]);
    } catch (error) {
      wrapDbError('users.save', error);
    }
  }

  async upsertGoogleUser(params: {
    uid: string;
    email: string;
    nama: string;
    username: string;
    role: UserRole;
  }): Promise<UserEntity> {
    try {
      const existingByEmail = await db
        .select()
        .from(users)
        .where(eq(users.email, params.email))
        .limit(1);

      if (existingByEmail[0]) {
        const updated = await db
          .update(users)
          .set({
            uid: params.uid,
            nama: existingByEmail[0].nama || params.nama,
          })
          .where(eq(users.id, existingByEmail[0].id))
          .returning();
        return this.mapRow(updated[0]);
      }

      const rows = await db
        .insert(users)
        .values({
          uid: params.uid,
          email: params.email,
          nama: params.nama,
          username: params.username,
          passwordHash: null,
          role: params.role,
        })
        .onConflictDoUpdate({
          target: users.uid,
          set: { email: params.email, nama: params.nama },
        })
        .returning();
      return this.mapRow(rows[0]);
    } catch (error) {
      wrapDbError('users.upsertGoogleUser', error);
    }
  }

  async update(id: number, partial: Partial<UserEntity>): Promise<UserEntity> {
    try {
      const patch: Partial<typeof users.$inferInsert> = {};
      if (partial.nama !== undefined) patch.nama = partial.nama;
      if (partial.email !== undefined) patch.email = partial.email;
      if (partial.username !== undefined) patch.username = partial.username;
      if (partial.passwordHash !== undefined) patch.passwordHash = partial.passwordHash;
      if (partial.role !== undefined) patch.role = partial.role;

      const rows = await db.update(users).set(patch).where(eq(users.id, id)).returning();
      if (!rows[0]) throw new EntityNotFoundException('User', id);
      return this.mapRow(rows[0]);
    } catch (error) {
      if (error instanceof EntityNotFoundException) throw error;
      wrapDbError('users.update', error);
    }
  }

  async delete(id: number): Promise<void> {
    try {
      await db.delete(users).where(eq(users.id, id));
    } catch (error) {
      wrapDbError('users.delete', error);
    }
  }

  private mapRow(row: typeof users.$inferSelect): UserEntity {
    return {
      id: row.id,
      uid: row.uid,
      nama: row.nama,
      username: row.username,
      email: row.email,
      passwordHash: row.passwordHash,
      role: (row.role === 'ADMIN' ? 'ADMIN' : 'STUDENT') as UserRole,
      createdAt: row.createdAt,
    };
  }
}

export class PgStudentRepository implements IStudentRepository {
  async findById(id: number): Promise<StudentEntity | null> {
    try {
      const rows = await db.select().from(students).where(eq(students.id, id)).limit(1);
      return rows[0] ?? null;
    } catch (error) {
      wrapDbError('students.findById', error);
    }
  }

  async findAll(): Promise<StudentEntity[]> {
    try {
      return await db.select().from(students).orderBy(students.nim);
    } catch (error) {
      wrapDbError('students.findAll', error);
    }
  }

  async findByUserId(userId: number): Promise<StudentEntity | null> {
    try {
      const rows = await db
        .select()
        .from(students)
        .where(eq(students.userId, userId))
        .limit(1);
      return rows[0] ?? null;
    } catch (error) {
      wrapDbError('students.findByUserId', error);
    }
  }

  async findByNim(nim: string): Promise<StudentEntity | null> {
    try {
      const rows = await db
        .select()
        .from(students)
        .where(eq(students.nim, nim.trim().toUpperCase()))
        .limit(1);
      return rows[0] ?? null;
    } catch (error) {
      wrapDbError('students.findByNim', error);
    }
  }

  async countAll(): Promise<number> {
    try {
      const rows = await db.select({ total: count() }).from(students);
      return Number(rows[0]?.total ?? 0);
    } catch (error) {
      wrapDbError('students.countAll', error);
    }
  }

  async save(entity: Omit<StudentEntity, 'id' | 'createdAt'>): Promise<StudentEntity> {
    try {
      const rows = await db
        .insert(students)
        .values({
          userId: entity.userId,
          nim: entity.nim,
          nama: entity.nama,
          prodi: entity.prodi,
        })
        .returning();
      return rows[0];
    } catch (error) {
      wrapDbError('students.save', error);
    }
  }

  async update(id: number, partial: Partial<StudentEntity>): Promise<StudentEntity> {
    try {
      const patch: Partial<typeof students.$inferInsert> = {};
      if (partial.nama !== undefined) patch.nama = partial.nama;
      if (partial.prodi !== undefined) patch.prodi = partial.prodi;
      const rows = await db
        .update(students)
        .set(patch)
        .where(eq(students.id, id))
        .returning();
      if (!rows[0]) throw new EntityNotFoundException('Student', id);
      return rows[0];
    } catch (error) {
      if (error instanceof EntityNotFoundException) throw error;
      wrapDbError('students.update', error);
    }
  }

  async delete(id: number): Promise<void> {
    try {
      await db.delete(students).where(eq(students.id, id));
    } catch (error) {
      wrapDbError('students.delete', error);
    }
  }
}

export class PgMenuRepository implements IMenuRepository {
  async findById(id: number): Promise<MenuEntity | null> {
    try {
      const rows = await db.select().from(menus).where(eq(menus.id, id)).limit(1);
      return rows[0] ? this.mapRow(rows[0]) : null;
    } catch (error) {
      wrapDbError('menus.findById', error);
    }
  }

  async findAll(): Promise<MenuEntity[]> {
    try {
      const rows = await db.select().from(menus).orderBy(menus.id);
      return rows.map((r) => this.mapRow(r));
    } catch (error) {
      wrapDbError('menus.findAll', error);
    }
  }

  async save(entity: Omit<MenuEntity, 'id' | 'createdAt'>): Promise<MenuEntity> {
    try {
      const rows = await db
        .insert(menus)
        .values({
          namaMenu: entity.namaMenu,
          deskripsi: entity.deskripsi,
          kategori: entity.kategori,
          harga: entity.harga,
          foto: entity.foto,
          statusKetersediaan: entity.statusKetersediaan,
        })
        .returning();
      return this.mapRow(rows[0]);
    } catch (error) {
      wrapDbError('menus.save', error);
    }
  }

  async update(id: number, partial: Partial<MenuEntity>): Promise<MenuEntity> {
    try {
      const patch: Partial<typeof menus.$inferInsert> = {};
      if (partial.namaMenu !== undefined) patch.namaMenu = partial.namaMenu;
      if (partial.deskripsi !== undefined) patch.deskripsi = partial.deskripsi;
      if (partial.kategori !== undefined) patch.kategori = partial.kategori;
      if (partial.harga !== undefined) patch.harga = partial.harga;
      if (partial.foto !== undefined) patch.foto = partial.foto;
      if (partial.statusKetersediaan !== undefined) {
        patch.statusKetersediaan = partial.statusKetersediaan;
      }

      const rows = await db.update(menus).set(patch).where(eq(menus.id, id)).returning();
      if (!rows[0]) throw new EntityNotFoundException('Menu', id);
      return this.mapRow(rows[0]);
    } catch (error) {
      if (error instanceof EntityNotFoundException) throw error;
      wrapDbError('menus.update', error);
    }
  }

  async delete(id: number): Promise<void> {
    try {
      await db.delete(menus).where(eq(menus.id, id));
    } catch (error) {
      wrapDbError('menus.delete', error);
    }
  }

  private mapRow(row: typeof menus.$inferSelect): MenuEntity {
    return {
      id: row.id,
      namaMenu: row.namaMenu,
      deskripsi: row.deskripsi,
      kategori: row.kategori,
      harga: row.harga,
      foto: row.foto,
      statusKetersediaan: (row.statusKetersediaan === 'HABIS'
        ? 'HABIS'
        : 'TERSEDIA') as AvailabilityStatus,
      createdAt: row.createdAt,
    };
  }
}

export class PgDailyMenuRepository implements IDailyMenuRepository {
  async findById(id: number): Promise<DailyMenuEntity | null> {
    try {
      const rows = await db
        .select()
        .from(dailyMenus)
        .where(eq(dailyMenus.id, id))
        .limit(1);
      return rows[0] ? this.mapRow(rows[0]) : null;
    } catch (error) {
      wrapDbError('dailyMenus.findById', error);
    }
  }

  async findAll(): Promise<DailyMenuEntity[]> {
    try {
      const rows = await db.select().from(dailyMenus);
      return rows.map((r) => this.mapRow(r));
    } catch (error) {
      wrapDbError('dailyMenus.findAll', error);
    }
  }

  async findByMenuAndDate(menuId: number, tanggal: string): Promise<DailyMenuEntity | null> {
    try {
      const rows = await db
        .select()
        .from(dailyMenus)
        .where(and(eq(dailyMenus.menuId, menuId), eq(dailyMenus.tanggal, tanggal)))
        .limit(1);
      return rows[0] ? this.mapRow(rows[0]) : null;
    } catch (error) {
      wrapDbError('dailyMenus.findByMenuAndDate', error);
    }
  }

  async upsertDailyMenu(
    menuId: number,
    tanggal: string,
    status: DailyMenuStatus,
  ): Promise<DailyMenuEntity> {
    try {
      const rows = await db
        .insert(dailyMenus)
        .values({ menuId, tanggal, status })
        .onConflictDoUpdate({
          target: [dailyMenus.menuId, dailyMenus.tanggal],
          set: { status },
        })
        .returning();
      return this.mapRow(rows[0]);
    } catch (error) {
      wrapDbError('dailyMenus.upsertDailyMenu', error);
    }
  }

  async findByDateWithDetails(tanggal: string): Promise<DailyMenuWithDetails[]> {
    try {
      const rows = await db
        .select({
          dailyMenuId: dailyMenus.id,
          menuId: menus.id,
          tanggal: dailyMenus.tanggal,
          dailyStatus: dailyMenus.status,
          namaMenu: menus.namaMenu,
          deskripsi: menus.deskripsi,
          kategori: menus.kategori,
          harga: menus.harga,
          foto: menus.foto,
          statusKetersediaan: menus.statusKetersediaan,
          selectionCount: sql<number>`COALESCE(COUNT(${menuSelections.id}), 0)::int`,
        })
        .from(dailyMenus)
        .innerJoin(menus, eq(dailyMenus.menuId, menus.id))
        .leftJoin(menuSelections, eq(menuSelections.dailyMenuId, dailyMenus.id))
        .where(eq(dailyMenus.tanggal, tanggal))
        .groupBy(dailyMenus.id, menus.id)
        .orderBy(menus.id);

      return rows.map((r) => ({
        dailyMenuId: r.dailyMenuId,
        menuId: r.menuId,
        tanggal: r.tanggal,
        dailyStatus: (r.dailyStatus === 'NONAKTIF'
          ? 'NONAKTIF'
          : 'AKTIF') as DailyMenuStatus,
        namaMenu: r.namaMenu,
        deskripsi: r.deskripsi,
        kategori: r.kategori,
        harga: r.harga,
        foto: r.foto,
        statusKetersediaan: (r.statusKetersediaan === 'HABIS'
          ? 'HABIS'
          : 'TERSEDIA') as AvailabilityStatus,
        selectionCount: Number(r.selectionCount ?? 0),
      }));
    } catch (error) {
      wrapDbError('dailyMenus.findByDateWithDetails', error);
    }
  }

  async save(entity: Omit<DailyMenuEntity, 'id'>): Promise<DailyMenuEntity> {
    return this.upsertDailyMenu(entity.menuId, entity.tanggal, entity.status);
  }

  async update(id: number, partial: Partial<DailyMenuEntity>): Promise<DailyMenuEntity> {
    try {
      const patch: Partial<typeof dailyMenus.$inferInsert> = {};
      if (partial.status !== undefined) patch.status = partial.status;
      const rows = await db
        .update(dailyMenus)
        .set(patch)
        .where(eq(dailyMenus.id, id))
        .returning();
      if (!rows[0]) throw new EntityNotFoundException('DailyMenu', id);
      return this.mapRow(rows[0]);
    } catch (error) {
      if (error instanceof EntityNotFoundException) throw error;
      wrapDbError('dailyMenus.update', error);
    }
  }

  async delete(id: number): Promise<void> {
    try {
      await db.delete(dailyMenus).where(eq(dailyMenus.id, id));
    } catch (error) {
      wrapDbError('dailyMenus.delete', error);
    }
  }

  private mapRow(row: typeof dailyMenus.$inferSelect): DailyMenuEntity {
    return {
      id: row.id,
      menuId: row.menuId,
      tanggal: row.tanggal,
      status: (row.status === 'NONAKTIF' ? 'NONAKTIF' : 'AKTIF') as DailyMenuStatus,
    };
  }
}

export class PgSelectionPeriodRepository implements ISelectionPeriodRepository {
  async findByDate(tanggal: string): Promise<SelectionPeriodEntity | null> {
    try {
      const rows = await db
        .select()
        .from(selectionPeriods)
        .where(eq(selectionPeriods.tanggal, tanggal))
        .limit(1);
      return rows[0] ? this.mapRow(rows[0]) : null;
    } catch (error) {
      wrapDbError('selectionPeriods.findByDate', error);
    }
  }

  async upsertPeriod(params: {
    tanggal: string;
    waktuMulai: string;
    waktuSelesai: string;
    status: PeriodStatus;
  }): Promise<SelectionPeriodEntity> {
    try {
      const rows = await db
        .insert(selectionPeriods)
        .values({
          tanggal: params.tanggal,
          waktuMulai: params.waktuMulai,
          waktuSelesai: params.waktuSelesai,
          status: params.status,
          updatedAt: new Date(),
        })
        .onConflictDoUpdate({
          target: selectionPeriods.tanggal,
          set: {
            waktuMulai: params.waktuMulai,
            waktuSelesai: params.waktuSelesai,
            status: params.status,
            updatedAt: new Date(),
          },
        })
        .returning();
      return this.mapRow(rows[0]);
    } catch (error) {
      wrapDbError('selectionPeriods.upsertPeriod', error);
    }
  }

  private mapRow(row: typeof selectionPeriods.$inferSelect): SelectionPeriodEntity {
    return {
      id: row.id,
      tanggal: row.tanggal,
      waktuMulai: row.waktuMulai,
      waktuSelesai: row.waktuSelesai,
      status: (row.status === 'CLOSED' ? 'CLOSED' : 'OPEN') as PeriodStatus,
      updatedAt: row.updatedAt,
    };
  }
}

export class PgMenuSelectionRepository implements IMenuSelectionRepository {
  async findById(id: number): Promise<MenuSelectionEntity | null> {
    try {
      const rows = await db
        .select()
        .from(menuSelections)
        .where(eq(menuSelections.id, id))
        .limit(1);
      return rows[0] ?? null;
    } catch (error) {
      wrapDbError('menuSelections.findById', error);
    }
  }

  async findAll(): Promise<MenuSelectionEntity[]> {
    try {
      return await db.select().from(menuSelections).orderBy(desc(menuSelections.updatedAt));
    } catch (error) {
      wrapDbError('menuSelections.findAll', error);
    }
  }

  async findByStudentAndDate(
    studentId: number,
    tanggal: string,
  ): Promise<MenuSelectionEntity | null> {
    try {
      const rows = await db
        .select()
        .from(menuSelections)
        .where(
          and(
            eq(menuSelections.studentId, studentId),
            eq(menuSelections.tanggal, tanggal),
          ),
        )
        .limit(1);
      return rows[0] ?? null;
    } catch (error) {
      wrapDbError('menuSelections.findByStudentAndDate', error);
    }
  }

  async upsertSelection(params: {
    studentId: number;
    dailyMenuId: number;
    tanggal: string;
  }): Promise<MenuSelectionEntity> {
    try {
      const now = new Date();
      const rows = await db
        .insert(menuSelections)
        .values({
          studentId: params.studentId,
          dailyMenuId: params.dailyMenuId,
          tanggal: params.tanggal,
          status: 'TERKONFIRMASI',
          createdAt: now,
          updatedAt: now,
        })
        .onConflictDoUpdate({
          target: [menuSelections.studentId, menuSelections.tanggal],
          set: {
            dailyMenuId: params.dailyMenuId,
            status: 'TERKONFIRMASI',
            updatedAt: now,
          },
        })
        .returning();
      return rows[0];
    } catch (error) {
      wrapDbError('menuSelections.upsertSelection', error);
    }
  }

  async findDetailsByDate(tanggal: string): Promise<SelectionRecordDetail[]> {
    return this.findDetailsRange({ startDate: tanggal, endDate: tanggal });
  }

  async findDetailsByStudent(studentId: number): Promise<SelectionRecordDetail[]> {
    try {
      const rows = await db
        .select({
          id: menuSelections.id,
          studentId: students.id,
          nim: students.nim,
          studentName: students.nama,
          prodi: students.prodi,
          dailyMenuId: dailyMenus.id,
          menuId: menus.id,
          namaMenu: menus.namaMenu,
          harga: menus.harga,
          foto: menus.foto,
          tanggal: menuSelections.tanggal,
          status: menuSelections.status,
          createdAt: menuSelections.createdAt,
          updatedAt: menuSelections.updatedAt,
        })
        .from(menuSelections)
        .innerJoin(students, eq(menuSelections.studentId, students.id))
        .innerJoin(dailyMenus, eq(menuSelections.dailyMenuId, dailyMenus.id))
        .innerJoin(menus, eq(dailyMenus.menuId, menus.id))
        .where(eq(menuSelections.studentId, studentId))
        .orderBy(desc(menuSelections.tanggal), desc(menuSelections.updatedAt));

      return rows.map((r) => ({
        ...r,
        createdAt: r.createdAt.toISOString(),
        updatedAt: r.updatedAt.toISOString(),
      }));
    } catch (error) {
      wrapDbError('menuSelections.findDetailsByStudent', error);
    }
  }

  async findDetailsRange(params: {
    startDate?: string;
    endDate?: string;
    menuId?: number;
    search?: string;
  }): Promise<SelectionRecordDetail[]> {
    try {
      const conditions = [];
      if (params.startDate) conditions.push(gte(menuSelections.tanggal, params.startDate));
      if (params.endDate) conditions.push(lte(menuSelections.tanggal, params.endDate));
      if (params.menuId) conditions.push(eq(menus.id, params.menuId));

      const query = db
        .select({
          id: menuSelections.id,
          studentId: students.id,
          nim: students.nim,
          studentName: students.nama,
          prodi: students.prodi,
          dailyMenuId: dailyMenus.id,
          menuId: menus.id,
          namaMenu: menus.namaMenu,
          harga: menus.harga,
          foto: menus.foto,
          tanggal: menuSelections.tanggal,
          status: menuSelections.status,
          createdAt: menuSelections.createdAt,
          updatedAt: menuSelections.updatedAt,
        })
        .from(menuSelections)
        .innerJoin(students, eq(menuSelections.studentId, students.id))
        .innerJoin(dailyMenus, eq(menuSelections.dailyMenuId, dailyMenus.id))
        .innerJoin(menus, eq(dailyMenus.menuId, menus.id));

      const rows =
        conditions.length > 0
          ? await query
              .where(and(...conditions))
              .orderBy(desc(menuSelections.tanggal), desc(menuSelections.updatedAt))
          : await query.orderBy(desc(menuSelections.tanggal), desc(menuSelections.updatedAt));

      const mapped = rows.map((r) => ({
        ...r,
        createdAt: r.createdAt.toISOString(),
        updatedAt: r.updatedAt.toISOString(),
      }));

      const q = (params.search ?? '').trim().toLowerCase();
      if (!q) return mapped;
      return mapped.filter(
        (item) =>
          item.studentName.toLowerCase().includes(q) ||
          item.nim.toLowerCase().includes(q) ||
          item.namaMenu.toLowerCase().includes(q),
      );
    } catch (error) {
      wrapDbError('menuSelections.findDetailsRange', error);
    }
  }

  async countByDate(tanggal: string): Promise<number> {
    try {
      const rows = await db
        .select({ total: count() })
        .from(menuSelections)
        .where(eq(menuSelections.tanggal, tanggal));
      return Number(rows[0]?.total ?? 0);
    } catch (error) {
      wrapDbError('menuSelections.countByDate', error);
    }
  }

  async getDailyCountsInRange(
    startDate: string,
    endDate: string,
  ): Promise<Array<{ tanggal: string; menuId: number; namaMenu: string; count: number }>> {
    try {
      const rows = await db
        .select({
          tanggal: menuSelections.tanggal,
          menuId: menus.id,
          namaMenu: menus.namaMenu,
          count: sql<number>`COUNT(${menuSelections.id})::int`,
        })
        .from(menuSelections)
        .innerJoin(dailyMenus, eq(menuSelections.dailyMenuId, dailyMenus.id))
        .innerJoin(menus, eq(dailyMenus.menuId, menus.id))
        .where(
          and(
            gte(menuSelections.tanggal, startDate),
            lte(menuSelections.tanggal, endDate),
          ),
        )
        .groupBy(menuSelections.tanggal, menus.id, menus.namaMenu);

      return rows.map((r) => ({
        tanggal: r.tanggal,
        menuId: r.menuId,
        namaMenu: r.namaMenu,
        count: Number(r.count ?? 0),
      }));
    } catch (error) {
      wrapDbError('menuSelections.getDailyCountsInRange', error);
    }
  }

  async save(
    entity: Omit<MenuSelectionEntity, 'id' | 'createdAt' | 'updatedAt'>,
  ): Promise<MenuSelectionEntity> {
    return this.upsertSelection({
      studentId: entity.studentId,
      dailyMenuId: entity.dailyMenuId,
      tanggal: entity.tanggal,
    });
  }

  async update(
    id: number,
    partial: Partial<MenuSelectionEntity>,
  ): Promise<MenuSelectionEntity> {
    try {
      const patch: Partial<typeof menuSelections.$inferInsert> = {
        updatedAt: new Date(),
      };
      if (partial.dailyMenuId !== undefined) patch.dailyMenuId = partial.dailyMenuId;
      if (partial.status !== undefined) patch.status = partial.status;

      const rows = await db
        .update(menuSelections)
        .set(patch)
        .where(eq(menuSelections.id, id))
        .returning();
      if (!rows[0]) throw new EntityNotFoundException('MenuSelection', id);
      return rows[0];
    } catch (error) {
      if (error instanceof EntityNotFoundException) throw error;
      wrapDbError('menuSelections.update', error);
    }
  }

  async delete(id: number): Promise<void> {
    try {
      await db.delete(menuSelections).where(eq(menuSelections.id, id));
    } catch (error) {
      wrapDbError('menuSelections.delete', error);
    }
  }
}

export class PgSystemSettingsRepository implements ISystemSettingsRepository {
  async getAll(): Promise<Record<string, string>> {
    try {
      const rows = await db.select().from(systemSettings);
      const map: Record<string, string> = {};
      for (const r of rows) {
        map[r.key] = r.value;
      }
      return map;
    } catch (error) {
      wrapDbError('systemSettings.getAll', error);
    }
  }

  async setMany(entries: Record<string, string>): Promise<Record<string, string>> {
    try {
      const now = new Date();
      for (const [key, value] of Object.entries(entries)) {
        await db
          .insert(systemSettings)
          .values({ key, value: String(value), updatedAt: now })
          .onConflictDoUpdate({
            target: systemSettings.key,
            set: { value: String(value), updatedAt: now },
          });
      }
      return this.getAll();
    } catch (error) {
      wrapDbError('systemSettings.setMany', error);
    }
  }
}
