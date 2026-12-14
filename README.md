# KantinCheck

Sistem Pencatatan Menu & Pilihan Menu Harian Mahasiswa Institut Teknologi Del.

| Komponen | Versi |
| --- | --- |
| Java / Spring Boot | 25 / 4.1.2 |
| UI | Vaadin 25.3.4 (server-side, `framework/view`) |
| Database | PostgreSQL via JDBC murni (H2 mode PostgreSQL untuk lokal & test) |
| Password | BCrypt (`spring-security-crypto`) |
| Test | JUnit 5, Karibu Testing 2.7.3, JaCoCo 0.8.14 |
| CI/CD | Jenkins (8 stage) + Trivy + SonarQube + Deploy Delcom |

## Arsitektur
`domain ← usecase ← adapter / framework`, dengan `config/AppConfig` sebagai composition root.

## Menjalankan lokal
```bash
cp .env.example .env        # tanpa DB_* aplikasi memakai H2 lokal
./mvnw spring-boot:run
```

## Build seperti Jenkins
```bash
./mvnw -B clean verify -Pproduction   # build bundle Vaadin production + test + JaCoCo
./mvnw -B clean verify -Pcoverage     # tambah pemeriksaan JaCoCo 100%
```

## Variabel `.env` (Delcom)
| Variabel | Keterangan |
| --- | --- |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | PostgreSQL (alias lama `SQL_*` tetap didukung) |
| `DB_URL` | JDBC URL lengkap (menimpa `DB_HOST`/`DB_PORT`/`DB_NAME`) |
| `SESSION_SECRET` | Rahasia token sesi (>= 16 karakter) |
| `ADMIN_PASSCODE` | Opsional; kosong = admin awal `admin` / `admin123` |
| `OPENAI_ENDPOINT`, `OPENAI_KEY`, `OPENAI_MODEL` | AI OpenAI-compatible (alias `OPENAI_BASE_URL` / `OPENAI_API_KEY`) |
| `APP_PORT` | Port aplikasi |

Tanpa kunci AI, aplikasi memakai ringkasan statistik lokal.

## Troubleshooting deploy
Jika Delcom menampilkan "did not start listening on port", baca `logs/app.log`
website tersebut: pesan error Java di sana adalah penyebab sebenarnya.
