# KantinCheck — Sistem Pencatatan Menu & Pilihan Menu Harian Kampus

**KantinCheck** adalah aplikasi web full-stack untuk pengelola kantin dan mahasiswa **Institut Teknologi Del** dalam mengelola menu harian, mencatat pilihan makan mahasiswa per tanggal, memantau distribusi popularitas menu secara real-time, serta menganalisis tren minat mahasiswa menggunakan AI.

---

### User Review & Critical Decisions

> [!IMPORTANT]
> Seluruh keputusan utama berikut telah dikonfirmasi pada tahap klarifikasi dan menjadi acuan arsitektur implementasi:

- **Stack Aplikasi**: Aplikasi web live full-stack menggunakan **React + Vite + Express (TypeScript)** dengan penerapan pola **Clean Architecture** (`domain`, `usecase`, `adapter`, `config`, `framework`).
- **Database Relasional**: Menggunakan **Cloud SQL (PostgreSQL)** dengan Drizzle ORM untuk menyimpan data pengguna, mahasiswa, master menu, jadwal menu harian, periode pemilihan, dan pilihan menu mahasiswa secara persisten.
- **Layanan Kecerdasan Buatan**: Menggunakan **Gemini API** di sisi server (`@google/genai`) untuk menganalisis popularitas dan tren menu, dilengkapi fallback analitik statistik lokal agar fitur utama tetap berjalan saat layanan AI tidak tersedia.
- **Halaman Awal**: Aplikasi langsung dibuka pada **Halaman Login** yang modern dengan autentikasi email/username & password serta dukungan pendaftaran mahasiswa, penyiapan admin awal, dan opsi masuk akun Google.

---

### 1. Overview & Core Concept

- **What It Does**:
  - **Untuk Admin Kantin**: Mengelola katalog makanan (nama, deskripsi, harga, foto, status ketersediaan), menyusun jadwal **Menu Harian** per tanggal, membuka/menutup **Periode Pemilihan** beserta batas waktunya, memantau mahasiswa yang sudah dan belum memilih, mengekspor riwayat ke CSV, serta menjalankan **Analisis AI** untuk rekomendasi menu berikutnya.
  - **Untuk Mahasiswa**: Login ke portal mahasiswa, melihat daftar menu tersedia hari ini beserta foto dan harga, memilih maksimal **1 menu aktif per tanggal** selama periode masih dibuka, mengubah pilihan sebelum batas waktu berakhir, dan melihat riwayat pilihan pribadi.
- **Target Audience / Persona**:
  - **Admin / Pengelola Kantin IT Del**: Membutuhkan ringkasan cepat jumlah porsi tiap menu agar persiapan dapur tepat sasaran dan bebas kelebihan/kekurangan stok.
  - **Mahasiswa IT Del**: Membutuhkan cara cepat dan jelas lewat desktop maupun ponsel untuk melihat menu hari ini dan mengunci pilihan makan sebelum jam makan siang.
- **Key Value**: Menggantikan pencatatan manual dengan satu sistem terpusat yang menegakkan aturan satu pilihan per mahasiswa per hari di level database, sekaligus memberikan visibilitas statistik instan.

---

### 2. User Experience & Visual Design

- **Key User Flows**:
  1. **Alur Login (Halaman Awal)**: Pengguna membuka aplikasi dan langsung melihat Halaman Login dengan logo **KantinCheck**, input email/username & password (dengan tombol lihat/sembunyikan password), pesan error yang informatif, tab daftar akun Mahasiswa (NIM, nama, email, password), penyiapan Admin pertama bila belum ada akun admin, serta tombol masuk Google.
  2. **Alur Admin**: Setelah login sebagai Admin, pengguna diarahkan ke **Dashboard Admin** yang menampilkan sapaan, 4 kartu KPI berbasis database (*Menu Aktif*, *Pilihan Hari Ini*, *Belum Memilih*, *Menu Terpopuler*), grid *Menu Hari Ini*, grafik donat *Distribusi Pilihan Menu*, tabel *Riwayat Pilihan*, grafik batang *7 Hari Terakhir*, panel *Aksi Cepat*, dan banner KantinCheck. Dari sidebar, Admin dapat berpindah ke **Menu Harian**, **Pilihan Menu**, **Riwayat**, **Analisis AI**, dan **Pengaturan**.
  3. **Alur Mahasiswa**: Setelah login sebagai Mahasiswa, pengguna masuk ke **Portal Mahasiswa** yang menampilkan status periode pemilihan hari ini, kartu menu harian lengkap dengan foto makanan, indikator menu yang sedang dipilih, tombol pilih/ubah pilihan, serta tab **Riwayat Saya** dan **Pengaturan Akun**.

- **Visual Identity & Theme**:
  - **Aesthetic Direction**: Modern, bersih, hangat, dan terstruktur layaknya dashboard operasional kampus—mengacu langsung pada konsep visual referensi dengan sidebar hijau gelap yang tegas dan area konten putih/abu-abu lembut yang lega.
  - **Color Palette (60-30-10)**:
    - *60% Neutral Canvas*: Soft gray `#F8FAFC` untuk latar utama dan putih bersih `#FFFFFF` untuk permukaan kartu.
    - *30% Structural Surfaces*: Sidebar hijau gelap `#064E3B` hingga `#032E23`, border halus `rgba(15, 23, 42, 0.08)`, dan teks utama slate gelap `#0F172A`.
    - *10% Accent & Semantic*: Emerald `#10B981` untuk menu aktif, tombol utama, dan item sidebar aktif; biru `#2563EB` untuk metrik pilihan hari ini; amber `#F59E0B` untuk status belum memilih; merah `#DC2626` untuk peringatan error atau menu habis (selalu disertai label teks/ikon, bukan warna semata).
  - **Typography & Hierarchy**:
    - *Display & Headings*: **Plus Jakarta Sans** (bobot 600–700) untuk judul halaman, nama brand, dan angka KPI.
    - *Body & Navigation*: **DM Sans** (bobot 400–500) untuk label menu, form, dan isi tabel agar nyaman dibaca pada ukuran 13px–15px.
    - *Tabular Numerals*: **JetBrains Mono** / `tabular-nums` untuk seluruh nominal harga (`Rp15.000`), NIM, jam pemilihan (`09:15`), persentase, dan angka grafik.
  - **Component Styling & Layout**:
    - Layout desktop (`1440px`) dengan sidebar kiri tetap selebar `256px` yang otomatis berubah menjadi drawer hamburger menu pada tablet dan smartphone.
    - Elevasi kartu tunggal dengan border hairline atau bayangan lembut tanpa kartu bertumpuk di dalam kartu.
    - Metadata (tanggal, harga, status) ditampilkan rapi dan ringkas tanpa clutter dekoratif; foto makanan nyata dan berkualitas tinggi untuk menu utama kantin.

- **Interactive Feedback & Motion**:
  - Transisi hover halus (`150ms–200ms`) pada kartu menu, baris tabel, dan tombol aksi cepat.
  - Skeleton loading pada kartu KPI dan grafik saat mengambil data PostgreSQL, empty state dengan tombol aksi utama saat menu/riwayat kosong, serta toast notifikasi jelas untuk setiap aksi tambah/ubah/hapus dan pemilihan menu.

---

### 3. Key Product Decisions & Trade-Offs

- **Clean Architecture di TypeScript Full-Stack**:
  - *Chosen Approach*: Memisahkan kode menjadi lapisan `domain` (entitas, aturan bisnis, exception `DomainException`/`EntityNotFoundException`/`ValidationException`, dan kontrak `IRepository<T, ID>`), `usecase` (orkestrasi alur bisnis), `adapter` (implementasi PostgreSQL/Drizzle, in-memory repository, adaptor Gemini AI, dan controller HTTP), `config` (`AppConfig` sebagai composition root), dan `framework` (server Express + UI React).
  - *Why*: Menjaga aturan bisnis tetap terisolasi dari detail database dan UI sehingga mudah diuji, dipelihara, dan konsisten dengan standar arsitektur bersih.
  - *Alternatives Considered*: Menempatkan query database langsung di handler Express—ditolak karena mencampur logika validasi aturan pemilihan dengan lapisan transport.

- **Cloud SQL PostgreSQL dengan Drizzle ORM**:
  - *Chosen Approach*: Menggunakan **Cloud SQL for PostgreSQL** dengan `pg` Pool (parameter terstruktur `SQL_HOST`, `SQL_USER`, `SQL_PASSWORD`, `SQL_DB_NAME`) dan **Drizzle ORM** untuk skema relasional dan constraint integritas (`UNIQUE(student_id, tanggal)` pada pilihan menu).
  - *Why*: Menjamin konsistensi relasional antara akun, mahasiswa, menu, jadwal harian, periode, dan pilihan mahasiswa tanpa risiko duplikasi pilihan.
  - *Alternatives Considered*: Penyimpanan lokal browser atau SQLite—ditolak karena tidak mendukung akses multi-pengguna terpusat secara nyata.

- **Autentikasi Hibrid Aman (Password Hashing + Firebase Auth)**:
  - *Chosen Approach*: Mendukung login **Email/Username + Password** menggunakan hashing `scrypt` di server dengan token sesi Bearer yang disimpan hanya di memori aplikasi (tidak di `localStorage`), sekaligus mendukung **Firebase Auth (Google Sign-In)** yang diverifikasi `firebase-admin` di server. Untuk penyiapan awal tanpa kredensial tertanam di kode, Admin pertama dapat diklaim langsung lewat formulir penyiapan awal jika belum ada akun Admin.
  - *Why*: Memenuhi kebutuhan UX login langsung dengan email/password sekaligus mematuhi mekanisme verifikasi Firebase Auth pada ekosistem Cloud SQL.

- **Analisis AI Gemini dengan Fallback Statistik Lokal**:
  - *Chosen Approach*: Endpoint server `/api/ai/analyze` memanggil `@google/genai` (`gemini-4-hydrogen`) dengan ringkasan data pilihan dan riwayat dari PostgreSQL. Jika API key tidak tersedia atau layanan AI gagal, sistem mengembalikan analisis statistik deterministik berbasis data aktual dengan penanda sumber fallback yang transparan.
  - *Why*: Menjamin keandalan operasional aplikasi kantin kapan pun tanpa membocorkan API key ke browser.

---

### 4. Technical Architecture & Data Strategy

- **Architecture & Component Diagram**:

```text
┌─────────────────────────────────────────────────────────────────────────┐
│                     Browser SPA (React + Tailwind)                      │
│  ┌────────────┐  ┌──────────────────────────┐  ┌─────────────────────┐  │
│  │ Login Page │  │ Admin Workspace          │  │ Student Portal      │  │
│  │            │  │ - Dashboard & Charts     │  │ - Menu Hari Ini     │  │
│  │            │  │ - Menu Harian & Periode  │  │ - Pilihan Aktif     │  │
│  │            │  │ - Pilihan, Riwayat, AI   │  │ - Riwayat Pribadi   │  │
│  └─────┬──────┘  └────────────┬─────────────┘  └──────────┬──────────┘  │
└────────┼──────────────────────┼───────────────────────────┼─────────────┘
         │                      │ HTTPS /api/* (Bearer Auth)│
         ▼                      ▼                           ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                  Framework & Config (Express + AppConfig)               │
│                  Middleware Auth (Role: ADMIN | STUDENT)                │
└────────────────────────────────────┬────────────────────────────────────┘
                                     │
                                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                          UseCase Layer                                  │
│  AuthUseCase · MenuUseCase · SelectionUseCase · StatsUseCase · AIUseCase│
└────────────┬──────────────────────────────────────────────┬─────────────┘
             │ Domain Ports (IRepository<T, ID>)            │ IAIPort
             ▼                                              ▼
┌─────────────────────────────────────┐      ┌────────────────────────────┐
│     Domain Layer (Pure TS)          │      │   Adapter Layer            │
│  Entities & Exceptions              │◄─────┤   - DrizzlePgRepositories  │
│  (Domain / Validation / NotFound)   │      │   - InMemoryRepositories   │
└─────────────────────────────────────┘      │   - GeminiAIAdapter        │
                                             └──────┬───────────────┬─────┘
                                                    │               │
                                                    ▼               ▼
                                          ┌──────────────┐  ┌─────────────┐
                                          │  Cloud SQL   │  │ Gemini API  │
                                          │ (PostgreSQL) │  │ (Server)    │
                                          └──────────────┘  └─────────────┘
```

- **Data Model & State**:
  - **Users (`users`)**: `id`, `uid` (opsional untuk Firebase), `nama`, `username`, `email` (unik), `password_hash`, `role` (`ADMIN` | `STUDENT`), `created_at`.
  - **Students (`students`)**: `id`, `user_id` (FK → `users.id`), `nim` (unik), `nama`, `jurusan`.
  - **Menus (`menus`)**: `id`, `nama_menu`, `deskripsi`, `harga`, `foto`, `status_ketersediaan` (`TERSEDIA` | `HABIS`), `created_at`.
  - **DailyMenus (`daily_menus`)**: `id`, `menu_id` (FK → `menus.id`), `tanggal` (YYYY-MM-DD), `status` (`AKTIF` | `NONAKTIF`), dengan constraint unik `(menu_id, tanggal)`.
  - **SelectionPeriods (`selection_periods`)**: `id`, `tanggal` (unik), `waktu_mulai`, `waktu_selesai`, `status` (`OPEN` | `CLOSED`).
  - **MenuSelections (`menu_selections`)**: `id`, `student_id` (FK → `students.id`), `daily_menu_id` (FK → `daily_menus.id`), `tanggal`, `created_at`, `updated_at`, dengan constraint unik `(student_id, tanggal)` untuk mencegah pilihan ganda pada tanggal yang sama.

- **Interactive Component & State Mapping**:
  - **Login & Auth State**: Memvalidasi input form, memanggil `POST /api/auth/login` atau `POST /api/auth/register-student` atau `POST /api/auth/google`, menyimpan token sesi di memori React state, dan me-render workspace sesuai `role`.
  - **Dashboard & Charts**: Memuat `GET /api/dashboard/summary` secara paralel untuk mengisi 4 kartu KPI, menu hari ini, proporsi donat, riwayat terbaru, dan tren 7 hari; setiap mutasi menu atau pilihan mahasiswa memicu refresh otomatis.
  - **Menu Harian & Periode**: Modal tambah/edit menu mengirim validasi payload ke `POST/PUT/DELETE /api/menus`, toggle ketersediaan & jadwal harian memanggil `PATCH /api/daily-menus`, dan kontrol buka/tutup periode memanggil `PUT /api/selection-periods`.
  - **Pilihan Mahasiswa**: Pemilihan/perubahan menu memanggil `POST /api/selections`; use case memverifikasi periode `OPEN`, menu berstatus `TERSEDIA` dan `AKTIF`, lalu melakukan upsert/update atomik untuk `(student_id, tanggal)`.
  - **Analisis AI**: Tombol analisis memicu `POST /api/ai/analyze` untuk menghasilkan ringkasan popularitas, perbandingan menu, pola minat mingguan, dan rekomendasi menu dengan loading state dan tampilan hasil terstruktur.

- **Security Safeguards**:
  - Seluruh API key (`GEMINI_API_KEY`) dan kredensial database (`SQL_*`) hanya diakses di server via environment variables tanpa pernah dikirim ke browser.
  - Seluruh query PostgreSQL menggunakan Drizzle ORM yang terparameterisasi serta validasi input dan otorisasi peran (`ADMIN` vs `STUDENT`) di setiap endpoint terlindungi.
  - Password pengguna di-hash menggunakan `crypto.scrypt` dengan salt acak di server, dan token sesi dikelola secara aman di memori klien tanpa penyimpanan sensitif di browser.
