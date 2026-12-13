import type { AuthSessionUser, UserEntity, UserRole } from '../domain/entities.ts';
import {
  EntityNotFoundException,
  ForbiddenException,
  UnauthorizedException,
  ValidationException,
} from '../domain/exceptions.ts';
import type { IStudentRepository, IUserRepository } from '../domain/repositories.ts';

export interface IPasswordHasher {
  hash(password: string): Promise<string>;
  verify(password: string, storedHash: string): Promise<boolean>;
}

export interface SessionTokenPayload {
  userId: number;
  role: UserRole;
  exp: number;
}

export interface ITokenService {
  sign(payload: Omit<SessionTokenPayload, 'exp'>, ttlSeconds?: number): string;
  verify(token: string): SessionTokenPayload | null;
}

export class AuthUseCase {
  constructor(
    private readonly userRepo: IUserRepository,
    private readonly studentRepo: IStudentRepository,
    private readonly passwordHasher: IPasswordHasher,
    private readonly tokenService: ITokenService,
    private readonly adminPasscodeProvider: () => string | undefined,
  ) {}

  async getBootstrapStatus(): Promise<{ hasAdmin: boolean; passcodeConfigured: boolean }> {
    const adminCount = await this.userRepo.countByRole('ADMIN');
    const configuredPasscode = (this.adminPasscodeProvider() ?? '').trim();
    return {
      hasAdmin: adminCount > 0,
      passcodeConfigured: configuredPasscode.length > 0,
    };
  }

  async claimInitialAdmin(input: {
    nama: string;
    username: string;
    email: string;
    password: string;
    passcode?: string;
  }): Promise<{ token: string; user: AuthSessionUser }> {
    const configuredPasscode = (this.adminPasscodeProvider() ?? '').trim();
    const adminCount = await this.userRepo.countByRole('ADMIN');

    if (configuredPasscode) {
      if ((input.passcode ?? '').trim() !== configuredPasscode) {
        throw new ForbiddenException('Passcode admin server tidak sesuai.');
      }
    } else if (adminCount > 0) {
      throw new ForbiddenException(
        'Akun Admin sudah terdaftar. Silakan login menggunakan akun Admin yang ada.',
      );
    }

    const nama = input.nama.trim();
    const username = input.username.trim().toLowerCase();
    const email = input.email.trim().toLowerCase();
    const password = input.password;

    if (!nama || nama.length < 2) {
      throw new ValidationException('Nama lengkap minimal 2 karakter.');
    }
    if (!username || username.length < 3) {
      throw new ValidationException('Username minimal 3 karakter.');
    }
    if (!email || !email.includes('@')) {
      throw new ValidationException('Format email tidak valid.');
    }
    if (!password || password.length < 6) {
      throw new ValidationException('Password minimal 6 karakter.');
    }

    const existing =
      (await this.userRepo.findByEmailOrUsername(email)) ??
      (await this.userRepo.findByEmailOrUsername(username));
    if (existing) {
      throw new ValidationException('Email atau username sudah digunakan.');
    }

    const passwordHash = await this.passwordHasher.hash(password);
    const created = await this.userRepo.save({
      uid: null,
      nama,
      username,
      email,
      passwordHash,
      role: 'ADMIN',
    });

    return this.buildAuthResponse(created);
  }

  async registerAccount(input: {
    nama: string;
    username: string;
    email: string;
    password: string;
    passcode?: string;
  }): Promise<{ token: string; user: AuthSessionUser }> {
    const configuredPasscode = (this.adminPasscodeProvider() ?? '').trim();
    if (configuredPasscode && (input.passcode ?? '').trim() !== configuredPasscode) {
      throw new ForbiddenException('Kode akses pendaftaran tidak sesuai.');
    }

    const nama = input.nama.trim();
    const username = input.username.trim().toLowerCase();
    const email = input.email.trim().toLowerCase();
    const password = input.password;

    if (!nama || nama.length < 2) {
      throw new ValidationException('Nama lengkap minimal 2 karakter.');
    }
    if (!username || username.length < 3) {
      throw new ValidationException('Username minimal 3 karakter.');
    }
    if (!email || !email.includes('@')) {
      throw new ValidationException('Format email tidak valid.');
    }
    if (!password || password.length < 6) {
      throw new ValidationException('Password minimal 6 karakter.');
    }

    const existing =
      (await this.userRepo.findByEmailOrUsername(email)) ??
      (await this.userRepo.findByEmailOrUsername(username));
    if (existing) {
      throw new ValidationException('Email atau username sudah terdaftar.');
    }

    const passwordHash = await this.passwordHasher.hash(password);
    const created = await this.userRepo.save({
      uid: null,
      nama,
      username,
      email,
      passwordHash,
      role: 'ADMIN',
    });

    return this.buildAuthResponse(created);
  }

  async registerStudent(input: {
    nama: string;
    nim: string;
    prodi?: string;
    username: string;
    email: string;
    password: string;
  }): Promise<{ token: string; user: AuthSessionUser }> {
    const nama = input.nama.trim();
    const nim = input.nim.trim().toUpperCase();
    const prodi = (input.prodi ?? 'Informatika').trim() || 'Informatika';
    const username = input.username.trim().toLowerCase();
    const email = input.email.trim().toLowerCase();
    const password = input.password;

    if (!nama || nama.length < 2) {
      throw new ValidationException('Nama mahasiswa minimal 2 karakter.');
    }
    if (!nim || nim.length < 5) {
      throw new ValidationException('NIM wajib diisi minimal 5 karakter.');
    }
    if (!username || username.length < 3) {
      throw new ValidationException('Username minimal 3 karakter.');
    }
    if (!email || !email.includes('@')) {
      throw new ValidationException('Format email tidak valid.');
    }
    if (!password || password.length < 6) {
      throw new ValidationException('Password minimal 6 karakter.');
    }

    const existingNim = await this.studentRepo.findByNim(nim);
    if (existingNim) {
      throw new ValidationException(`NIM ${nim} sudah terdaftar.`);
    }

    const existingUser =
      (await this.userRepo.findByEmailOrUsername(email)) ??
      (await this.userRepo.findByEmailOrUsername(username));
    if (existingUser) {
      throw new ValidationException('Email atau username sudah terdaftar.');
    }

    const passwordHash = await this.passwordHasher.hash(password);
    const createdUser = await this.userRepo.save({
      uid: null,
      nama,
      username,
      email,
      passwordHash,
      role: 'STUDENT',
    });

    await this.studentRepo.save({
      userId: createdUser.id,
      nim,
      nama,
      prodi,
    });

    return this.buildAuthResponse(createdUser);
  }

  async loginWithCredentials(input: {
    identifier: string;
    password: string;
  }): Promise<{ token: string; user: AuthSessionUser }> {
    const identifier = input.identifier.trim().toLowerCase();
    const password = input.password;

    if (!identifier || !password) {
      throw new ValidationException('Email/username dan password wajib diisi.');
    }

    const user = await this.userRepo.findByEmailOrUsername(identifier);
    if (!user || !user.passwordHash) {
      throw new UnauthorizedException('Email/username atau password salah.');
    }

    const isMatch = await this.passwordHasher.verify(password, user.passwordHash);
    if (!isMatch) {
      throw new UnauthorizedException('Email/username atau password salah.');
    }

    return this.buildAuthResponse(user);
  }

  async loginWithFirebaseUser(params: {
    uid: string;
    email: string;
    nama: string;
    requestedRole?: UserRole;
    nim?: string;
    prodi?: string;
  }): Promise<AuthSessionUser> {
    const email = params.email.trim().toLowerCase();
    const nama = params.nama.trim() || email.split('@')[0];

    let existing = await this.userRepo.findByUid(params.uid);
    if (!existing) {
      existing = await this.userRepo.findByEmailOrUsername(email);
    }

    let role: UserRole = existing?.role ?? 'STUDENT';
    if (!existing) {
      const adminCount = await this.userRepo.countByRole('ADMIN');
      if (adminCount === 0 && params.requestedRole === 'ADMIN') {
        role = 'ADMIN';
      } else {
        role = 'STUDENT';
      }
    }

    const baseUsername = email.split('@')[0].replace(/[^a-z0-9_.-]/g, '').slice(0, 20) || 'user';
    const user = await this.userRepo.upsertGoogleUser({
      uid: params.uid,
      email,
      nama,
      username: existing?.username ?? `${baseUsername}_${params.uid.slice(0, 5).toLowerCase()}`,
      role,
    });

    if (user.role === 'STUDENT') {
      const existingStudent = await this.studentRepo.findByUserId(user.id);
      if (!existingStudent) {
        const fallbackNim =
          params.nim?.trim().toUpperCase() ||
          `11S${String(24000 + user.id).slice(-5)}`;
        await this.studentRepo.save({
          userId: user.id,
          nim: fallbackNim,
          nama: user.nama,
          prodi: params.prodi?.trim() || 'Informatika',
        });
      }
    }

    return this.toSessionUser(user);
  }

  async resolveSessionUserFromToken(token: string): Promise<AuthSessionUser | null> {
    const payload = this.tokenService.verify(token);
    if (!payload) return null;
    const user = await this.userRepo.findById(payload.userId);
    if (!user) return null;
    return this.toSessionUser(user);
  }

  async updateProfile(
    userId: number,
    input: { nama: string; prodi?: string },
  ): Promise<AuthSessionUser> {
    const nama = input.nama.trim();
    if (!nama || nama.length < 2) {
      throw new ValidationException('Nama lengkap minimal 2 karakter.');
    }
    const existing = await this.userRepo.findById(userId);
    if (!existing) {
      throw new EntityNotFoundException('User', userId);
    }
    const updated = await this.userRepo.update(userId, { nama });
    if (updated.role === 'STUDENT') {
      const student = await this.studentRepo.findByUserId(userId);
      if (student) {
        await this.studentRepo.update(student.id, {
          nama,
          prodi: input.prodi?.trim() || student.prodi,
        });
      }
    }
    return this.toSessionUser(updated);
  }

  async changePassword(
    userId: number,
    input: { currentPassword?: string; newPassword: string },
  ): Promise<void> {
    const user = await this.userRepo.findById(userId);
    if (!user) {
      throw new EntityNotFoundException('User', userId);
    }
    if (!input.newPassword || input.newPassword.length < 6) {
      throw new ValidationException('Password baru minimal 6 karakter.');
    }
    if (user.passwordHash) {
      const ok = await this.passwordHasher.verify(
        input.currentPassword ?? '',
        user.passwordHash,
      );
      if (!ok) {
        throw new ValidationException('Password saat ini tidak cocok.');
      }
    }
    const passwordHash = await this.passwordHasher.hash(input.newPassword);
    await this.userRepo.update(userId, { passwordHash });
  }

  private async buildAuthResponse(
    user: UserEntity,
  ): Promise<{ token: string; user: AuthSessionUser }> {
    const token = this.tokenService.sign({ userId: user.id, role: user.role });
    const sessionUser = await this.toSessionUser(user);
    return { token, user: sessionUser };
  }

  private async toSessionUser(user: UserEntity): Promise<AuthSessionUser> {
    let studentId: number | null = null;
    let nim: string | null = null;
    let prodi: string | null = null;

    if (user.role === 'STUDENT') {
      const student = await this.studentRepo.findByUserId(user.id);
      if (student) {
        studentId = student.id;
        nim = student.nim;
        prodi = student.prodi;
      }
    }

    return {
      id: user.id,
      nama: user.nama,
      username: user.username,
      email: user.email,
      role: user.role,
      studentId,
      nim,
      prodi,
    };
  }
}
