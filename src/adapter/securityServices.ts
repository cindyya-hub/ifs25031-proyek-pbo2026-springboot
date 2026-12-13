import crypto from 'node:crypto';
import type { UserRole } from '../domain/entities.ts';
import type { IPasswordHasher, ITokenService, SessionTokenPayload } from '../usecase/AuthUseCase.ts';

export class ScryptPasswordHasher implements IPasswordHasher {
  async hash(password: string): Promise<string> {
    const salt = crypto.randomBytes(16).toString('hex');
    const derived = await new Promise<Buffer>((resolve, reject) => {
      crypto.scrypt(password, salt, 64, (err, key) => {
        if (err) reject(err);
        else resolve(key);
      });
    });
    return `${salt}:${derived.toString('hex')}`;
  }

  async verify(password: string, storedHash: string): Promise<boolean> {
    const parts = storedHash.split(':');
    if (parts.length !== 2) return false;
    const [salt, expectedHex] = parts;
    if (!salt || !expectedHex) return false;

    const derived = await new Promise<Buffer>((resolve, reject) => {
      crypto.scrypt(password, salt, 64, (err, key) => {
        if (err) reject(err);
        else resolve(key);
      });
    });

    const expectedBuf = Buffer.from(expectedHex, 'hex');
    if (expectedBuf.length !== derived.length) return false;
    return crypto.timingSafeEqual(expectedBuf, derived);
  }
}

export class HmacTokenService implements ITokenService {
  private readonly secret: string;

  constructor(secretFromEnv?: string) {
    this.secret =
      secretFromEnv && secretFromEnv.trim().length >= 16
        ? secretFromEnv.trim()
        : crypto.randomBytes(32).toString('hex');
  }

  sign(payload: Omit<SessionTokenPayload, 'exp'>, ttlSeconds = 60 * 60 * 24): string {
    const fullPayload: SessionTokenPayload = {
      userId: payload.userId,
      role: payload.role,
      exp: Math.floor(Date.now() / 1000) + ttlSeconds,
    };
    const encoded = Buffer.from(JSON.stringify(fullPayload)).toString('base64url');
    const signature = crypto
      .createHmac('sha256', this.secret)
      .update(encoded)
      .digest('base64url');
    return `${encoded}.${signature}`;
  }

  verify(token: string): SessionTokenPayload | null {
    const parts = token.split('.');
    if (parts.length !== 2) return null;
    const [encoded, signature] = parts;
    if (!encoded || !signature) return null;

    const expectedSig = crypto
      .createHmac('sha256', this.secret)
      .update(encoded)
      .digest('base64url');

    const sigBuf = Buffer.from(signature);
    const expBuf = Buffer.from(expectedSig);
    if (sigBuf.length !== expBuf.length || !crypto.timingSafeEqual(sigBuf, expBuf)) {
      return null;
    }

    try {
      const parsed = JSON.parse(Buffer.from(encoded, 'base64url').toString('utf8')) as {
        userId?: unknown;
        role?: unknown;
        exp?: unknown;
      };
      if (
        typeof parsed.userId !== 'number' ||
        (parsed.role !== 'ADMIN' && parsed.role !== 'STUDENT') ||
        typeof parsed.exp !== 'number'
      ) {
        return null;
      }
      if (parsed.exp < Math.floor(Date.now() / 1000)) {
        return null;
      }
      return {
        userId: parsed.userId,
        role: parsed.role as UserRole,
        exp: parsed.exp,
      };
    } catch {
      return null;
    }
  }
}
