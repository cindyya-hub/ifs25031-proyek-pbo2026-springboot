package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.ForbiddenException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.UnauthorizedException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.ValidationException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthUseCaseTest {

    @Mock
    private UserRepository userRepo;

    @Mock
    private StudentRepository studentRepo;

    private AuthUseCase useCase;
    private String configuredPasscode;

    private final AuthUseCase.PasswordHasher hasher = new AuthUseCase.PasswordHasher() {
        @Override
        public String hash(String raw) {
            return "hash:" + raw;
        }

        @Override
        public boolean verify(String raw, String storedHash) {
            return storedHash != null && storedHash.equals("hash:" + raw);
        }
    };

    private final AuthUseCase.TokenService tokens = new AuthUseCase.TokenService() {
        @Override
        public String sign(long userId, UserRole role, int ttlSeconds) {
            return "token-" + userId + "-" + role.name();
        }

        @Override
        public Optional<AuthUseCase.SessionPayload> verify(String token) {
            if ("valid-token".equals(token)) {
                return Optional.of(new AuthUseCase.SessionPayload(
                        5L, UserRole.ADMIN, System.currentTimeMillis() / 1000 + 60));
            }
            return Optional.empty();
        }
    };

    @BeforeEach
    void setUp() {
        configuredPasscode = "";
        useCase = new AuthUseCase(userRepo, studentRepo, hasher, tokens,
                () -> configuredPasscode);
    }

    @Test
    void bootstrapStatusReflectsAdminAndPasscode() {
        when(userRepo.countByRole(UserRole.ADMIN)).thenReturn(1L);

        AuthUseCase.BootstrapStatus status = useCase.getBootstrapStatus();

        assertThat(status.hasAdmin()).isTrue();
        assertThat(status.passcodeConfigured()).isFalse();
    }

    @Test
    void loginSucceedsWithMatchingPassword() {
        UserEntity admin = admin(1L, "hash:admin123");
        when(userRepo.findByEmailOrUsername("admin")).thenReturn(Optional.of(admin));

        AuthUseCase.AuthResult result = useCase.loginWithCredentials("admin", "admin123");

        assertThat(result.token()).isEqualTo("token-1-ADMIN");
        assertThat(result.user().username()).isEqualTo("admin");
        assertThat(result.user().role()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void loginRejectsWrongPasswordAndUnknownUser() {
        when(userRepo.findByEmailOrUsername("admin"))
                .thenReturn(Optional.of(admin(1L, "hash:admin123")));
        when(userRepo.findByEmailOrUsername("tidak-ada")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.loginWithCredentials("admin", "salah"))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> useCase.loginWithCredentials("tidak-ada", "apa saja"))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> useCase.loginWithCredentials("", ""))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void claimAdminRequiresConfiguredPasscode() {
        configuredPasscode = "RAHASIA-ADMIN";

        assertThatThrownBy(() -> useCase.claimInitialAdmin(
                "Admin Baru", "adminbaru", "baru@del.ac.id", "rahasia1", "salah"))
                .isInstanceOf(ForbiddenException.class);

        when(userRepo.findByEmailOrUsername(any())).thenReturn(Optional.empty());
        when(userRepo.save(any(UserEntity.class))).thenReturn(admin(2L, "hash:rahasia1"));

        AuthUseCase.AuthResult result = useCase.claimInitialAdmin(
                "Admin Baru", "adminbaru", "baru@del.ac.id", "rahasia1", "RAHASIA-ADMIN");

        assertThat(result.user().role()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void claimAdminIsBlockedWhenAdminAlreadyExistsWithoutPasscode() {
        when(userRepo.countByRole(UserRole.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> useCase.claimInitialAdmin(
                "Admin Baru", "adminbaru", "baru@del.ac.id", "rahasia1", null))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("sudah terdaftar");
    }

    @Test
    void registerAccountValidatesDuplicateEmail() {
        when(userRepo.findByEmailOrUsername("admin@del.ac.id"))
                .thenReturn(Optional.of(admin(1L, "hash:x")));

        assertThatThrownBy(() -> useCase.registerAccount(
                "Nama", "username", "admin@del.ac.id", "rahasia1", null))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("sudah terdaftar");
    }

    @Test
    void registerStudentCreatesUserAndStudentProfile() {
        when(userRepo.findByEmailOrUsername(any())).thenReturn(Optional.empty());
        when(studentRepo.findByNim("11S23999")).thenReturn(Optional.empty());
        when(userRepo.save(any(UserEntity.class))).thenReturn(new UserEntity(
                8L, null, "Mahasiswa Uji", "mhs", "mhs@del.ac.id",
                "hash:rahasia1", UserRole.STUDENT, Instant.now()));
        when(studentRepo.save(any(StudentEntity.class))).thenReturn(new StudentEntity(
                3L, 8L, "11S23999", "Mahasiswa Uji", "Informatika", Instant.now()));
        when(studentRepo.findByUserId(8L)).thenReturn(Optional.of(new StudentEntity(
                3L, 8L, "11S23999", "Mahasiswa Uji", "Informatika", Instant.now())));

        AuthUseCase.AuthResult result = useCase.registerStudent(
                "Mahasiswa Uji", "11s23999", "", "mhs", "mhs@del.ac.id", "rahasia1");

        assertThat(result.user().role()).isEqualTo(UserRole.STUDENT);
        assertThat(result.user().nim()).isEqualTo("11S23999");
    }

    @Test
    void registerStudentRejectsShortNim() {
        assertThatThrownBy(() -> useCase.registerStudent(
                "Mahasiswa Uji", "123", "", "mhs", "mhs@del.ac.id", "rahasia1"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("NIM");
    }

    @Test
    void updateProfileChangesNameAndStudentProdi() {
        when(userRepo.findById(8L)).thenReturn(Optional.of(new UserEntity(
                8L, null, "Lama", "mhs", "mhs@del.ac.id", "hash:x",
                UserRole.STUDENT, Instant.now())));
        when(userRepo.update(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(studentRepo.findByUserId(8L)).thenReturn(
                Optional.of(new StudentEntity(
                        3L, 8L, "11S23999", "Lama", "Informatika", Instant.now())),
                Optional.of(new StudentEntity(
                        3L, 8L, "11S23999", "Nama Baru", "Sistem Informasi", Instant.now())));

        AuthSessionUser updated = useCase.updateProfile(8L, "Nama Baru", "Sistem Informasi");

        assertThat(updated.nama()).isEqualTo("Nama Baru");
        assertThat(updated.prodi()).isEqualTo("Sistem Informasi");
    }

    @Test
    void updateProfileRequiresExistingUser() {
        when(userRepo.findById(77L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.updateProfile(77L, "Nama Baru", null))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void changePasswordValidatesCurrentPasswordAndLength() {
        UserEntity user = admin(1L, "hash:lama123");
        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(userRepo.update(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThatThrownBy(() -> useCase.changePassword(1L, "salah", "baru1234"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("tidak cocok");
        assertThatThrownBy(() -> useCase.changePassword(1L, "lama123", "123"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("minimal 8");

        useCase.changePassword(1L, "lama123", "baru1234");
    }

    @Test
    void resolveSessionUserReturnsUserForValidToken() {
        when(userRepo.findById(5L)).thenReturn(Optional.of(admin(5L, "hash:x")));

        assertThat(useCase.resolveSessionUserFromToken("valid-token"))
                .isPresent()
                .get()
                .extracting(AuthSessionUser::id)
                .isEqualTo(5L);
        assertThat(useCase.resolveSessionUserFromToken("token-palsu")).isEmpty();
    }

    private static UserEntity admin(long id, String passwordHash) {
        return new UserEntity(id, null, "Admin Kantin", "admin", "admin@itdel.ac.id",
                passwordHash, UserRole.ADMIN, Instant.now());
    }
}
