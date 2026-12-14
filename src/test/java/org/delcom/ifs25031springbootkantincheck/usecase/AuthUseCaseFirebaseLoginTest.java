package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthUseCaseFirebaseLoginTest {

    @Mock
    private UserRepository userRepo;

    @Mock
    private StudentRepository studentRepo;

    private AuthUseCase useCase;

    @BeforeEach
    void setUp() {
        AuthUseCase.PasswordHasher hasher = new AuthUseCase.PasswordHasher() {
            @Override
            public String hash(String raw) {
                return "hash:" + raw;
            }

            @Override
            public boolean verify(String raw, String storedHash) {
                return ("hash:" + raw).equals(storedHash);
            }
        };
        AuthUseCase.TokenService tokens = new AuthUseCase.TokenService() {
            @Override
            public String sign(long userId, UserRole role, int ttlSeconds) {
                return "token";
            }

            @Override
            public Optional<AuthUseCase.SessionPayload> verify(String token) {
                return Optional.empty();
            }
        };
        useCase = new AuthUseCase(userRepo, studentRepo, hasher, tokens, () -> "");
    }

    @Test
    void firstRequestedAdminBecomesAdminWithGeneratedUsername() {
        when(userRepo.findByUid("uid-1")).thenReturn(Optional.empty());
        when(userRepo.findByEmailOrUsername("budi@del.ac.id")).thenReturn(Optional.empty());
        when(userRepo.countByRole(UserRole.ADMIN)).thenReturn(0L);
        when(userRepo.upsertGoogleUser(any())).thenReturn(user(7L, UserRole.ADMIN, "budi_uid-1"));

        AuthSessionUser result = useCase.loginWithFirebaseUser(
                "uid-1", "Budi@Del.ac.id", "Budi", UserRole.ADMIN, null, null);

        ArgumentCaptor<UserRepository.GoogleUserData> captor =
                ArgumentCaptor.forClass(UserRepository.GoogleUserData.class);
        verify(userRepo).upsertGoogleUser(captor.capture());
        assertThat(captor.getValue().role()).isEqualTo(UserRole.ADMIN);
        assertThat(captor.getValue().username()).isEqualTo("budi_uid-1");
        assertThat(captor.getValue().email()).isEqualTo("budi@del.ac.id");
        assertThat(result.role()).isEqualTo(UserRole.ADMIN);
        verify(studentRepo, never()).save(any());
    }

    @Test
    void newStudentWithoutDetailsGetsGeneratedNimAndDefaultProdi() {
        when(userRepo.findByUid("abc")).thenReturn(Optional.empty());
        when(userRepo.findByEmailOrUsername("siti.a@del.ac.id")).thenReturn(Optional.empty());
        when(userRepo.countByRole(UserRole.ADMIN)).thenReturn(1L);
        when(userRepo.upsertGoogleUser(any())).thenReturn(user(3L, UserRole.STUDENT, "siti.a_abc"));
        when(studentRepo.findByUserId(3L)).thenReturn(Optional.empty());

        useCase.loginWithFirebaseUser("abc", "Siti.A@Del.ac.id", " ", UserRole.STUDENT, " ", " ");

        ArgumentCaptor<UserRepository.GoogleUserData> userCaptor =
                ArgumentCaptor.forClass(UserRepository.GoogleUserData.class);
        verify(userRepo).upsertGoogleUser(userCaptor.capture());
        assertThat(userCaptor.getValue().nama()).isEqualTo("siti.a");
        assertThat(userCaptor.getValue().role()).isEqualTo(UserRole.STUDENT);

        ArgumentCaptor<StudentEntity> studentCaptor = ArgumentCaptor.forClass(StudentEntity.class);
        verify(studentRepo).save(studentCaptor.capture());
        assertThat(studentCaptor.getValue().nim()).isEqualTo("11S24003");
        assertThat(studentCaptor.getValue().prodi()).isEqualTo("Informatika");
    }

    @Test
    void symbolOnlyEmailFallsBackToGenericSlugAndUsesGivenNim() {
        when(userRepo.findByUid("zz")).thenReturn(Optional.empty());
        when(userRepo.findByEmailOrUsername("+++@del.ac.id")).thenReturn(Optional.empty());
        when(userRepo.countByRole(UserRole.ADMIN)).thenReturn(2L);
        when(userRepo.upsertGoogleUser(any())).thenReturn(user(4L, UserRole.STUDENT, "user_zz"));
        when(studentRepo.findByUserId(4L)).thenReturn(Optional.empty());

        useCase.loginWithFirebaseUser(
                "zz", "+++@del.ac.id", "Nama", UserRole.ADMIN, "11s99999", "Sistem Informasi");

        ArgumentCaptor<UserRepository.GoogleUserData> userCaptor =
                ArgumentCaptor.forClass(UserRepository.GoogleUserData.class);
        verify(userRepo).upsertGoogleUser(userCaptor.capture());
        assertThat(userCaptor.getValue().username()).isEqualTo("user_zz");
        assertThat(userCaptor.getValue().role()).isEqualTo(UserRole.STUDENT);

        ArgumentCaptor<StudentEntity> studentCaptor = ArgumentCaptor.forClass(StudentEntity.class);
        verify(studentRepo).save(studentCaptor.capture());
        assertThat(studentCaptor.getValue().nim()).isEqualTo("11S99999");
        assertThat(studentCaptor.getValue().prodi()).isEqualTo("Sistem Informasi");
    }

    @Test
    void existingUserKeepsRoleAndUsernameAndStudentProfile() {
        UserEntity existing = user(5L, UserRole.STUDENT, "lama");
        when(userRepo.findByUid("uid-5")).thenReturn(Optional.of(existing));
        when(userRepo.upsertGoogleUser(any())).thenReturn(existing);
        when(studentRepo.findByUserId(5L)).thenReturn(Optional.of(
                new StudentEntity(9L, 5L, "11S00005", "Nama", "Informatika", Instant.now())));

        AuthSessionUser result = useCase.loginWithFirebaseUser(
                "uid-5", "lama@del.ac.id", "Nama", UserRole.STUDENT, null, null);

        ArgumentCaptor<UserRepository.GoogleUserData> captor =
                ArgumentCaptor.forClass(UserRepository.GoogleUserData.class);
        verify(userRepo).upsertGoogleUser(captor.capture());
        assertThat(captor.getValue().username()).isEqualTo("lama");
        assertThat(result.nim()).isEqualTo("11S00005");
        verify(studentRepo, never()).save(any());
        verify(userRepo, never()).countByRole(any());
    }

    private static UserEntity user(long id, UserRole role, String username) {
        return new UserEntity(id, "uid", "Nama", username, username + "@del.ac.id",
                null, role, Instant.now());
    }
}
