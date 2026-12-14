package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.ForbiddenException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.UnauthorizedException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.ValidationException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.UserRepository;

import java.util.Optional;
import java.util.function.Supplier;

public class AuthUseCase {

    public static final int DEFAULT_TOKEN_TTL_SECONDS = 60 * 60 * 24;

    private final UserRepository userRepo;
    private final StudentRepository studentRepo;
    private final PasswordHasher passwordHasher;
    private final TokenService tokenService;
    private final Supplier<String> adminPasscodeProvider;

    public AuthUseCase(
            UserRepository userRepo,
            StudentRepository studentRepo,
            PasswordHasher passwordHasher,
            TokenService tokenService,
            Supplier<String> adminPasscodeProvider
    ) {
        this.userRepo = userRepo;
        this.studentRepo = studentRepo;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
        this.adminPasscodeProvider = adminPasscodeProvider;
    }

    public BootstrapStatus getBootstrapStatus() {
        long adminCount = userRepo.countByRole(UserRole.ADMIN);
        String configuredPasscode = trim(adminPasscodeProvider.get());
        return new BootstrapStatus(adminCount > 0, !configuredPasscode.isEmpty());
    }

    public AuthResult claimInitialAdmin(
            String nama,
            String username,
            String email,
            String password,
            String passcode
    ) {
        String configuredPasscode = trim(adminPasscodeProvider.get());
        long adminCount = userRepo.countByRole(UserRole.ADMIN);

        if (!configuredPasscode.isEmpty()) {
            if (!trim(passcode).equals(configuredPasscode)) {
                throw new ForbiddenException("Passcode admin server tidak sesuai.");
            }
        } else if (adminCount > 0) {
            throw new ForbiddenException(
                    "Akun Admin sudah terdaftar. Silakan login menggunakan akun Admin yang ada.");
        }

        String cleanNama = trim(nama);
        String cleanUsername = trim(username).toLowerCase();
        String cleanEmail = trim(email).toLowerCase();

        validateRegistrationFields(cleanNama, cleanUsername, cleanEmail, password);

        if (userRepo.findByEmailOrUsername(cleanEmail).isPresent()
                || userRepo.findByEmailOrUsername(cleanUsername).isPresent()) {
            throw new ValidationException("Email atau username sudah digunakan.");
        }

        UserEntity created = userRepo.save(new UserEntity(
                0,
                null,
                cleanNama,
                cleanUsername,
                cleanEmail,
                passwordHasher.hash(password),
                UserRole.ADMIN,
                null
        ));

        return buildAuthResponse(created);
    }

    public AuthResult registerAccount(
            String nama,
            String username,
            String email,
            String password,
            String passcode
    ) {
        String configuredPasscode = trim(adminPasscodeProvider.get());
        if (!configuredPasscode.isEmpty() && !trim(passcode).equals(configuredPasscode)) {
            throw new ForbiddenException("Kode akses pendaftaran tidak sesuai.");
        }

        String cleanNama = trim(nama);
        String cleanUsername = trim(username).toLowerCase();
        String cleanEmail = trim(email).toLowerCase();

        validateRegistrationFields(cleanNama, cleanUsername, cleanEmail, password);

        if (userRepo.findByEmailOrUsername(cleanEmail).isPresent()
                || userRepo.findByEmailOrUsername(cleanUsername).isPresent()) {
            throw new ValidationException("Email atau username sudah terdaftar.");
        }

        UserEntity created = userRepo.save(new UserEntity(
                0,
                null,
                cleanNama,
                cleanUsername,
                cleanEmail,
                passwordHasher.hash(password),
                UserRole.ADMIN,
                null
        ));

        return buildAuthResponse(created);
    }

    public AuthResult registerStudent(
            String nama,
            String nim,
            String prodi,
            String username,
            String email,
            String password
    ) {
        String cleanNama = trim(nama);
        String cleanNim = trim(nim).toUpperCase();
        String cleanProdi = trim(prodi).isEmpty() ? "Informatika" : trim(prodi);
        String cleanUsername = trim(username).toLowerCase();
        String cleanEmail = trim(email).toLowerCase();

        if (cleanNama.length() < 2) {
            throw new ValidationException("Nama mahasiswa minimal 2 karakter.");
        }
        if (cleanNim.length() < 5) {
            throw new ValidationException("NIM wajib diisi minimal 5 karakter.");
        }
        validateRegistrationFields(cleanNama, cleanUsername, cleanEmail, password);

        if (studentRepo.findByNim(cleanNim).isPresent()) {
            throw new ValidationException("NIM " + cleanNim + " sudah terdaftar.");
        }
        if (userRepo.findByEmailOrUsername(cleanEmail).isPresent()
                || userRepo.findByEmailOrUsername(cleanUsername).isPresent()) {
            throw new ValidationException("Email atau username sudah terdaftar.");
        }

        UserEntity createdUser = userRepo.save(new UserEntity(
                0,
                null,
                cleanNama,
                cleanUsername,
                cleanEmail,
                passwordHasher.hash(password),
                UserRole.STUDENT,
                null
        ));

        studentRepo.save(new org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity(
                0,
                createdUser.id(),
                cleanNim,
                cleanNama,
                cleanProdi,
                null
        ));

        return buildAuthResponse(createdUser);
    }

    public AuthResult loginWithCredentials(String identifier, String password) {
        String cleanIdentifier = trim(identifier).toLowerCase();

        if (cleanIdentifier.isEmpty() || password == null || password.isEmpty()) {
            throw new ValidationException("Email/username dan password wajib diisi.");
        }

        UserEntity user = userRepo.findByEmailOrUsername(cleanIdentifier)
                .orElseThrow(() -> new UnauthorizedException(
                        "Email/username atau password salah."));

        if (user.passwordHash() == null
                || !passwordHasher.verify(password, user.passwordHash())) {
            throw new UnauthorizedException("Email/username atau password salah.");
        }

        return buildAuthResponse(user);
    }

    public AuthSessionUser loginWithFirebaseUser(
            String uid,
            String email,
            String nama,
            UserRole requestedRole,
            String nim,
            String prodi
    ) {
        String cleanEmail = trim(email).toLowerCase();
        String cleanNama = trim(nama).isEmpty()
                ? cleanEmail.split("@")[0]
                : trim(nama);

        Optional<UserEntity> existing = userRepo.findByUid(uid);
        if (existing.isEmpty()) {
            existing = userRepo.findByEmailOrUsername(cleanEmail);
        }

        UserRole role = existing.map(UserEntity::role).orElseGet(() -> {
            long adminCount = userRepo.countByRole(UserRole.ADMIN);
            return adminCount == 0 && requestedRole == UserRole.ADMIN
                    ? UserRole.ADMIN
                    : UserRole.STUDENT;
        });

        String slug = cleanEmail.split("@")[0].replaceAll("[^a-z0-9_.-]", "");
        if (slug.isEmpty()) {
            slug = "user";
        }
        String baseUsername = slug.substring(0, Math.min(20, slug.length()));
        String suffix = uid.substring(0, Math.min(5, uid.length())).toLowerCase();
        String username = existing.map(UserEntity::username).orElse(baseUsername + "_" + suffix);

        UserEntity user = userRepo.upsertGoogleUser(new UserRepository.GoogleUserData(
                uid, cleanEmail, cleanNama, username, role));

        if (user.role() == UserRole.STUDENT && studentRepo.findByUserId(user.id()).isEmpty()) {
            String fallbackNim = !trim(nim).isEmpty()
                    ? trim(nim).toUpperCase()
                    : "11S" + String.format("%05d", (24000 + user.id()) % 100000);
            studentRepo.save(new org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity(
                    0,
                    user.id(),
                    fallbackNim,
                    user.nama(),
                    trim(prodi).isEmpty() ? "Informatika" : trim(prodi),
                    null
            ));
        }

        return toSessionUser(user);
    }

    public Optional<AuthSessionUser> resolveSessionUserFromToken(String token) {
        return tokenService.verify(token)
                .flatMap(payload -> userRepo.findById(payload.userId()))
                .map(this::toSessionUser);
    }

    public AuthSessionUser updateProfile(long userId, String nama, String prodi) {
        String cleanNama = trim(nama);
        if (cleanNama.length() < 2) {
            throw new ValidationException("Nama lengkap minimal 2 karakter.");
        }

        UserEntity existing = userRepo.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));

        UserEntity updated = userRepo.update(new UserEntity(
                existing.id(),
                existing.uid(),
                cleanNama,
                existing.username(),
                existing.email(),
                existing.passwordHash(),
                existing.role(),
                existing.createdAt()
        ));

        if (updated.role() == UserRole.STUDENT) {
            studentRepo.findByUserId(userId).ifPresent(student ->
                    studentRepo.update(new org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity(
                            student.id(),
                            student.userId(),
                            student.nim(),
                            cleanNama,
                            trim(prodi).isEmpty() ? student.prodi() : trim(prodi),
                            student.createdAt()
                    )));
        }

        return toSessionUser(updated);
    }

    public void changePassword(long userId, String currentPassword, String newPassword) {
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));

        if (newPassword == null || newPassword.length() < 8) {
            throw new ValidationException("Password baru minimal 8 karakter.");
        }
        if (user.passwordHash() != null
                && !passwordHasher.verify(currentPassword == null ? "" : currentPassword,
                user.passwordHash())) {
            throw new ValidationException("Password saat ini tidak cocok.");
        }

        userRepo.update(new UserEntity(
                user.id(),
                user.uid(),
                user.nama(),
                user.username(),
                user.email(),
                passwordHasher.hash(newPassword),
                user.role(),
                user.createdAt()
        ));
    }

    private void validateRegistrationFields(
            String nama,
            String username,
            String email,
            String password
    ) {
        if (nama.length() < 2) {
            throw new ValidationException("Nama lengkap minimal 2 karakter.");
        }
        if (username.length() < 3) {
            throw new ValidationException("Username minimal 3 karakter.");
        }
        if (email.isEmpty() || !email.contains("@")) {
            throw new ValidationException("Format email tidak valid.");
        }
        if (password == null || password.length() < 8) {
            throw new ValidationException("Password minimal 8 karakter.");
        }
    }

    private AuthResult buildAuthResponse(UserEntity user) {
        String token = tokenService.sign(user.id(), user.role(), DEFAULT_TOKEN_TTL_SECONDS);
        return new AuthResult(token, toSessionUser(user));
    }

    private AuthSessionUser toSessionUser(UserEntity user) {
        Long studentId = null;
        String nim = null;
        String prodi = null;

        if (user.role() == UserRole.STUDENT) {
            Optional<org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity> student =
                    studentRepo.findByUserId(user.id());
            if (student.isPresent()) {
                studentId = student.get().id();
                nim = student.get().nim();
                prodi = student.get().prodi();
            }
        }

        return new AuthSessionUser(
                user.id(),
                user.nama(),
                user.username(),
                user.email(),
                user.role(),
                studentId,
                nim,
                prodi
        );
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    public record BootstrapStatus(boolean hasAdmin, boolean passcodeConfigured) {
    }

    public record AuthResult(String token, AuthSessionUser user) {
    }

    public record SessionPayload(long userId, UserRole role, long exp) {
    }

    public interface PasswordHasher {

        String hash(String raw);

        boolean verify(String raw, String storedHash);
    }

    public interface TokenService {

        String sign(long userId, UserRole role, int ttlSeconds);

        Optional<SessionPayload> verify(String token);
    }
}
