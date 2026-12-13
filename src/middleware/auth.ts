import type { NextFunction, Request, Response } from 'express';
import type { AuthSessionUser, UserRole } from '../domain/entities.ts';
import { adminAuth } from '../lib/firebase-admin.ts';
import type { AuthUseCase } from '../usecase/AuthUseCase.ts';

export interface AuthRequest extends Request {
  authUser?: AuthSessionUser;
}

export function createAuthMiddleware(authUseCase: AuthUseCase) {
  const requireAuth = async (
    req: AuthRequest,
    res: Response,
    next: NextFunction,
  ): Promise<void> => {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      res.status(401).json({ error: 'Sesi login diperlukan.' });
      return;
    }

    const token = authHeader.slice('Bearer '.length).trim();
    if (!token) {
      res.status(401).json({ error: 'Token sesi kosong.' });
      return;
    }

    try {
      // 1. Check KantinCheck HMAC session token
      const sessionUser = await authUseCase.resolveSessionUserFromToken(token);
      if (sessionUser) {
        req.authUser = sessionUser;
        next();
        return;
      }

      // 2. Fallback: verify Firebase ID token
      const decoded = await adminAuth.verifyIdToken(token);
      req.authUser = await authUseCase.loginWithFirebaseUser({
        uid: decoded.uid,
        email: decoded.email ?? `${decoded.uid}@firebase.local`,
        nama: decoded.name ?? decoded.email?.split('@')[0] ?? 'Pengguna Del',
      });
      next();
    } catch (error) {
      console.error('Auth verification error:', error);
      res.status(401).json({ error: 'Token sesi tidak valid atau telah berakhir.' });
    }
  };

  const requireRole = (role: UserRole) => {
    return (req: AuthRequest, res: Response, next: NextFunction): void => {
      if (!req.authUser) {
        res.status(401).json({ error: 'Unauthorized' });
        return;
      }
      if (req.authUser.role !== role) {
        res.status(403).json({
          error:
            role === 'ADMIN'
              ? 'Hanya Admin Kantin yang dapat mengakses fitur ini.'
              : 'Fitur ini khusus untuk Mahasiswa.',
        });
        return;
      }
      next();
    };
  };

  return { requireAuth, requireRole };
}
