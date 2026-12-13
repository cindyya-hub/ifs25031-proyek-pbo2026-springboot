import 'dotenv/config';
import express, { type NextFunction, type Request, type Response } from 'express';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { AppConfig } from './src/config/AppConfig.ts';
import { getTodayWIB } from './src/domain/dateUtils.ts';
import { DomainException } from './src/domain/exceptions.ts';
import { adminAuth } from './src/lib/firebase-admin.ts';
import type { AuthRequest } from './src/middleware/auth.ts';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

async function startServer() {
  const app = express();
  const config = new AppConfig();
  const { requireAuth, requireRole } = config.authMiddleware;

  app.set('trust proxy', 1);
  app.use(express.json({ limit: '5mb' }));

  // Lazy database seed on first API request (never runs eager DB probes on boot)
  app.use('/api', async (_req: Request, _res: Response, next: NextFunction) => {
    try {
      await config.seedUseCase.ensureSeeded();
      next();
    } catch (error) {
      next(error);
    }
  });

  // --- Auth Routes ---
  app.get('/api/auth/bootstrap-status', async (_req: Request, res: Response, next: NextFunction) => {
    try {
      const status = await config.authUseCase.getBootstrapStatus();
      res.json(status);
    } catch (error) {
      next(error);
    }
  });

  app.post('/api/auth/claim-admin', async (req: Request, res: Response, next: NextFunction) => {
    try {
      const result = await config.authUseCase.claimInitialAdmin({
        nama: String(req.body?.nama ?? ''),
        username: String(req.body?.username ?? ''),
        email: String(req.body?.email ?? ''),
        password: String(req.body?.password ?? ''),
        passcode: req.body?.passcode !== undefined ? String(req.body.passcode) : undefined,
      });
      res.status(201).json(result);
    } catch (error) {
      next(error);
    }
  });

  app.post('/api/auth/register', async (req: Request, res: Response, next: NextFunction) => {
    try {
      const result = await config.authUseCase.registerAccount({
        nama: String(req.body?.nama ?? ''),
        username: String(req.body?.username ?? ''),
        email: String(req.body?.email ?? ''),
        password: String(req.body?.password ?? ''),
        passcode: req.body?.passcode !== undefined ? String(req.body.passcode) : undefined,
      });
      res.status(201).json(result);
    } catch (error) {
      next(error);
    }
  });

  app.post('/api/auth/register-student', async (req: Request, res: Response, next: NextFunction) => {
    try {
      const result = await config.authUseCase.registerStudent({
        nama: String(req.body?.nama ?? ''),
        nim: String(req.body?.nim ?? ''),
        prodi: req.body?.prodi !== undefined ? String(req.body.prodi) : undefined,
        username: String(req.body?.username ?? ''),
        email: String(req.body?.email ?? ''),
        password: String(req.body?.password ?? ''),
      });
      res.status(201).json(result);
    } catch (error) {
      next(error);
    }
  });

  app.post('/api/auth/login', async (req: Request, res: Response, next: NextFunction) => {
    try {
      const result = await config.authUseCase.loginWithCredentials({
        identifier: String(req.body?.identifier ?? ''),
        password: String(req.body?.password ?? ''),
      });
      res.json(result);
    } catch (error) {
      next(error);
    }
  });

  app.post('/api/auth/google', async (req: Request, res: Response, next: NextFunction) => {
    try {
      const authHeader = req.headers.authorization;
      const token =
        authHeader && authHeader.startsWith('Bearer ')
          ? authHeader.slice('Bearer '.length).trim()
          : '';
      if (!token) {
        res.status(401).json({ error: 'Token Google/Firebase diperlukan.' });
        return;
      }

      const decoded = await adminAuth.verifyIdToken(token);
      const user = await config.authUseCase.loginWithFirebaseUser({
        uid: decoded.uid,
        email: decoded.email ?? `${decoded.uid}@firebase.local`,
        nama: decoded.name ?? decoded.email?.split('@')[0] ?? 'Pengguna IT Del',
        requestedRole: req.body?.requestedRole === 'ADMIN' ? 'ADMIN' : 'STUDENT',
        nim: req.body?.nim !== undefined ? String(req.body.nim) : undefined,
        prodi: req.body?.prodi !== undefined ? String(req.body.prodi) : undefined,
      });
      res.json({ user });
    } catch (error) {
      next(error);
    }
  });

  app.get('/api/auth/me', requireAuth, (req: AuthRequest, res: Response) => {
    res.json({ user: req.authUser });
  });

  app.put('/api/auth/profile', requireAuth, async (req: AuthRequest, res: Response, next: NextFunction) => {
    try {
      const updated = await config.authUseCase.updateProfile(req.authUser!.id, {
        nama: String(req.body?.nama ?? ''),
        prodi: req.body?.prodi !== undefined ? String(req.body.prodi) : undefined,
      });
      res.json({ user: updated });
    } catch (error) {
      next(error);
    }
  });

  app.put('/api/auth/password', requireAuth, async (req: AuthRequest, res: Response, next: NextFunction) => {
    try {
      await config.authUseCase.changePassword(req.authUser!.id, {
        currentPassword:
          req.body?.currentPassword !== undefined
            ? String(req.body.currentPassword)
            : undefined,
        newPassword: String(req.body?.newPassword ?? ''),
      });
      res.json({ message: 'Password berhasil diperbarui.' });
    } catch (error) {
      next(error);
    }
  });

  // --- Shared Menu & Settings Routes ---
  app.get('/api/menus', requireAuth, async (_req: AuthRequest, res: Response, next: NextFunction) => {
    try {
      const menus = await config.menuUseCase.listAllMenus();
      res.json({ menus });
    } catch (error) {
      next(error);
    }
  });

  app.get('/api/daily-menus', requireAuth, async (req: AuthRequest, res: Response, next: NextFunction) => {
    try {
      const tanggal =
        typeof req.query['tanggal'] === 'string' ? req.query['tanggal'] : getTodayWIB();
      const dailyMenus = await config.menuUseCase.listDailyMenus(tanggal);
      res.json({ tanggal, dailyMenus });
    } catch (error) {
      next(error);
    }
  });

  app.get('/api/settings', requireAuth, async (_req: AuthRequest, res: Response, next: NextFunction) => {
    try {
      const settings = await config.settingsRepo.getAll();
      res.json({ settings });
    } catch (error) {
      next(error);
    }
  });

  // --- Admin Routes ---
  app.get(
    '/api/dashboard/summary',
    requireAuth,
    requireRole('ADMIN'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        const tanggal =
          typeof req.query['tanggal'] === 'string' ? req.query['tanggal'] : undefined;
        const summary = await config.dashboardStatsUseCase.getDashboardSummary(tanggal);
        res.json(summary);
      } catch (error) {
        next(error);
      }
    },
  );

  app.post(
    '/api/menus',
    requireAuth,
    requireRole('ADMIN'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        const menu = await config.menuUseCase.createMenu({
          namaMenu: String(req.body?.namaMenu ?? ''),
          deskripsi: req.body?.deskripsi !== undefined ? String(req.body.deskripsi) : '',
          kategori: req.body?.kategori !== undefined ? String(req.body.kategori) : 'Makanan Utama',
          harga: Number(req.body?.harga),
          foto: req.body?.foto !== undefined ? String(req.body.foto) : undefined,
          statusKetersediaan:
            req.body?.statusKetersediaan === 'HABIS' ? 'HABIS' : 'TERSEDIA',
          assignToDate:
            req.body?.assignToDate !== undefined
              ? String(req.body.assignToDate)
              : getTodayWIB(),
        });
        res.status(201).json({ menu });
      } catch (error) {
        next(error);
      }
    },
  );

  app.put(
    '/api/menus/:id',
    requireAuth,
    requireRole('ADMIN'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        const id = Number(req.params['id']);
        const menu = await config.menuUseCase.updateMenu(id, {
          namaMenu:
            req.body?.namaMenu !== undefined ? String(req.body.namaMenu) : undefined,
          deskripsi:
            req.body?.deskripsi !== undefined ? String(req.body.deskripsi) : undefined,
          kategori:
            req.body?.kategori !== undefined ? String(req.body.kategori) : undefined,
          harga: req.body?.harga !== undefined ? Number(req.body.harga) : undefined,
          foto: req.body?.foto !== undefined ? String(req.body.foto) : undefined,
          statusKetersediaan:
            req.body?.statusKetersediaan !== undefined
              ? req.body.statusKetersediaan === 'HABIS'
                ? 'HABIS'
                : 'TERSEDIA'
              : undefined,
        });
        res.json({ menu });
      } catch (error) {
        next(error);
      }
    },
  );

  app.delete(
    '/api/menus/:id',
    requireAuth,
    requireRole('ADMIN'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        const id = Number(req.params['id']);
        await config.menuUseCase.deleteMenu(id);
        res.json({ deleted: true });
      } catch (error) {
        next(error);
      }
    },
  );

  app.put(
    '/api/daily-menus/status',
    requireAuth,
    requireRole('ADMIN'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        await config.menuUseCase.setDailyMenuStatus({
          menuId: Number(req.body?.menuId),
          tanggal: String(req.body?.tanggal ?? getTodayWIB()),
          status: req.body?.status === 'NONAKTIF' ? 'NONAKTIF' : 'AKTIF',
        });
        res.json({ updated: true });
      } catch (error) {
        next(error);
      }
    },
  );

  app.get(
    '/api/admin/selections',
    requireAuth,
    requireRole('ADMIN'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        const tanggal =
          typeof req.query['tanggal'] === 'string' ? req.query['tanggal'] : undefined;
        const search =
          typeof req.query['search'] === 'string' ? req.query['search'] : undefined;
        const overview = await config.selectionUseCase.getAdminSelectionsOverview({
          tanggal,
          search,
        });
        res.json(overview);
      } catch (error) {
        next(error);
      }
    },
  );

  app.put(
    '/api/admin/selection-period',
    requireAuth,
    requireRole('ADMIN'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        const period = await config.selectionUseCase.updatePeriod({
          tanggal: String(req.body?.tanggal ?? getTodayWIB()),
          waktuMulai: String(req.body?.waktuMulai ?? '06:00'),
          waktuSelesai: String(req.body?.waktuSelesai ?? '22:00'),
          status: req.body?.status === 'CLOSED' ? 'CLOSED' : 'OPEN',
        });
        res.json({ period });
      } catch (error) {
        next(error);
      }
    },
  );

  app.get(
    '/api/admin/history',
    requireAuth,
    requireRole('ADMIN'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        const startDate =
          typeof req.query['startDate'] === 'string' && req.query['startDate']
            ? req.query['startDate']
            : undefined;
        const endDate =
          typeof req.query['endDate'] === 'string' && req.query['endDate']
            ? req.query['endDate']
            : undefined;
        const menuId =
          typeof req.query['menuId'] === 'string' && req.query['menuId']
            ? Number(req.query['menuId'])
            : undefined;
        const search =
          typeof req.query['search'] === 'string' ? req.query['search'] : undefined;

        const records = await config.selectionUseCase.getHistory({
          startDate,
          endDate,
          menuId,
          search,
        });
        res.json({ records });
      } catch (error) {
        next(error);
      }
    },
  );

  app.post(
    '/api/admin/ai-insights',
    requireAuth,
    requireRole('ADMIN'),
    async (_req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        const insights = await config.aiInsightsUseCase.generateInsights();
        res.json({ insights });
      } catch (error) {
        next(error);
      }
    },
  );

  app.put(
    '/api/settings',
    requireAuth,
    requireRole('ADMIN'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        const updates: Record<string, string> = {};
        if (typeof req.body?.campus_name === 'string') {
          updates['campus_name'] = req.body.campus_name.trim() || 'Institut Teknologi Del';
        }
        if (typeof req.body?.default_waktu_mulai === 'string') {
          updates['default_waktu_mulai'] = req.body.default_waktu_mulai;
        }
        if (typeof req.body?.default_waktu_selesai === 'string') {
          updates['default_waktu_selesai'] = req.body.default_waktu_selesai;
        }
        if (typeof req.body?.canteen_slogan === 'string') {
          updates['canteen_slogan'] = req.body.canteen_slogan.trim();
        }
        const settings = await config.settingsRepo.setMany(updates);
        res.json({ settings });
      } catch (error) {
        next(error);
      }
    },
  );

  // --- Student Routes ---
  app.get(
    '/api/student/overview',
    requireAuth,
    requireRole('STUDENT'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        if (!req.authUser?.studentId) {
          res.status(400).json({ error: 'Profil mahasiswa belum terhubung.' });
          return;
        }
        const [studentState, dailyMenus] = await Promise.all([
          config.selectionUseCase.getStudentTodayAndHistory(req.authUser.studentId),
          config.menuUseCase.listDailyMenus(getTodayWIB()),
        ]);
        res.json({
          ...studentState,
          dailyMenus: dailyMenus.filter((dm) => dm.dailyStatus === 'AKTIF'),
        });
      } catch (error) {
        next(error);
      }
    },
  );

  app.post(
    '/api/student/select',
    requireAuth,
    requireRole('STUDENT'),
    async (req: AuthRequest, res: Response, next: NextFunction) => {
      try {
        if (!req.authUser?.studentId) {
          res.status(400).json({ error: 'Profil mahasiswa belum terhubung.' });
          return;
        }
        const selection = await config.selectionUseCase.selectMenuForStudent({
          studentId: req.authUser.studentId,
          dailyMenuId: Number(req.body?.dailyMenuId),
          tanggal: req.body?.tanggal !== undefined ? String(req.body.tanggal) : undefined,
        });
        res.json({ selection });
      } catch (error) {
        next(error);
      }
    },
  );

  // Error Handler
  app.use('/api', (err: unknown, _req: Request, res: Response, _next: NextFunction) => {
    if (err instanceof DomainException) {
      res.status(err.statusCode).json({ error: err.message, code: err.code });
      return;
    }
    console.error('Unhandled API error:', err);
    const message =
      err instanceof Error ? err.message : 'Terjadi kesalahan pada server.';
    res.status(500).json({ error: message });
  });

  // Frontend middleware (Vite in dev, dist in prod)
  if (process.env['NODE_ENV'] !== 'production') {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, 'dist');
    if (fs.existsSync(distPath)) {
      app.use(express.static(distPath));
      app.get('*', (_req, res) => {
        res.sendFile(path.join(distPath, 'index.html'));
      });
    }
  }

  const port = 3000;
  app.listen(port, '0.0.0.0', () => {
    console.log(`KantinCheck server running on http://0.0.0.0:${port}`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start KantinCheck server:', err);
  process.exit(1);
});
