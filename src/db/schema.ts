import { relations } from 'drizzle-orm';
import {
  integer,
  pgTable,
  serial,
  text,
  timestamp,
  uniqueIndex,
} from 'drizzle-orm/pg-core';

export const users = pgTable('users', {
  id: serial('id').primaryKey(),
  uid: text('uid').unique(),
  nama: text('nama').notNull(),
  username: text('username').notNull().unique(),
  email: text('email').notNull().unique(),
  passwordHash: text('password_hash'),
  role: text('role').notNull().default('STUDENT'), // 'ADMIN' | 'STUDENT'
  createdAt: timestamp('created_at').defaultNow().notNull(),
});

export const students = pgTable('students', {
  id: serial('id').primaryKey(),
  userId: integer('user_id')
    .references(() => users.id, { onDelete: 'cascade' })
    .notNull()
    .unique(),
  nim: text('nim').notNull().unique(),
  nama: text('nama').notNull(),
  prodi: text('prodi').notNull().default('Informatika'),
  createdAt: timestamp('created_at').defaultNow().notNull(),
});

export const menus = pgTable('menus', {
  id: serial('id').primaryKey(),
  namaMenu: text('nama_menu').notNull(),
  deskripsi: text('deskripsi').notNull().default(''),
  kategori: text('kategori').notNull().default('Makanan Utama'),
  harga: integer('harga').notNull(),
  foto: text('foto').notNull(),
  statusKetersediaan: text('status_ketersediaan').notNull().default('TERSEDIA'), // 'TERSEDIA' | 'HABIS'
  createdAt: timestamp('created_at').defaultNow().notNull(),
});

export const dailyMenus = pgTable(
  'daily_menus',
  {
    id: serial('id').primaryKey(),
    menuId: integer('menu_id')
      .references(() => menus.id, { onDelete: 'cascade' })
      .notNull(),
    tanggal: text('tanggal').notNull(), // YYYY-MM-DD
    status: text('status').notNull().default('AKTIF'), // 'AKTIF' | 'NONAKTIF'
  },
  (table) => [
    uniqueIndex('daily_menus_menu_tanggal_idx').on(table.menuId, table.tanggal),
  ],
);

export const selectionPeriods = pgTable('selection_periods', {
  id: serial('id').primaryKey(),
  tanggal: text('tanggal').notNull().unique(), // YYYY-MM-DD
  waktuMulai: text('waktu_mulai').notNull().default('06:00'),
  waktuSelesai: text('waktu_selesai').notNull().default('11:30'),
  status: text('status').notNull().default('OPEN'), // 'OPEN' | 'CLOSED'
  updatedAt: timestamp('updated_at').defaultNow().notNull(),
});

export const menuSelections = pgTable(
  'menu_selections',
  {
    id: serial('id').primaryKey(),
    studentId: integer('student_id')
      .references(() => students.id, { onDelete: 'cascade' })
      .notNull(),
    dailyMenuId: integer('daily_menu_id')
      .references(() => dailyMenus.id, { onDelete: 'cascade' })
      .notNull(),
    tanggal: text('tanggal').notNull(), // YYYY-MM-DD
    status: text('status').notNull().default('TERKONFIRMASI'),
    createdAt: timestamp('created_at').defaultNow().notNull(),
    updatedAt: timestamp('updated_at').defaultNow().notNull(),
  },
  (table) => [
    uniqueIndex('menu_selections_student_tanggal_idx').on(table.studentId, table.tanggal),
  ],
);

export const systemSettings = pgTable('system_settings', {
  id: serial('id').primaryKey(),
  key: text('key').notNull().unique(),
  value: text('value').notNull(),
  updatedAt: timestamp('updated_at').defaultNow().notNull(),
});

export const usersRelations = relations(users, ({ one }) => ({
  student: one(students, {
    fields: [users.id],
    references: [students.userId],
  }),
}));

export const studentsRelations = relations(students, ({ one, many }) => ({
  user: one(users, {
    fields: [students.userId],
    references: [users.id],
  }),
  selections: many(menuSelections),
}));

export const menusRelations = relations(menus, ({ many }) => ({
  dailyMenus: many(dailyMenus),
}));

export const dailyMenusRelations = relations(dailyMenus, ({ one, many }) => ({
  menu: one(menus, {
    fields: [dailyMenus.menuId],
    references: [menus.id],
  }),
  selections: many(menuSelections),
}));

export const menuSelectionsRelations = relations(menuSelections, ({ one }) => ({
  student: one(students, {
    fields: [menuSelections.studentId],
    references: [students.id],
  }),
  dailyMenu: one(dailyMenus, {
    fields: [menuSelections.dailyMenuId],
    references: [dailyMenus.id],
  }),
}));
