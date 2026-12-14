package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.repository.DailyMenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuSelectionRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SelectionPeriodRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.UserRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class SeedUseCase {
    private static final String PRODI_INFORMATIKA = "Informatika";
    private static final String PRODI_SISTEM_INFORMASI = "Sistem Informasi";

    private static final List<SampleMenu> SAMPLE_MENUS = List.of(
            new SampleMenu(
                    "Nasi Ayam Bakar",
                    "Ayam bakar bumbu kecap manis asap dengan nasi hangat, lalapan segar, dan sambal terasi.",
                    "Makanan Utama",
                    15000,
                    "/src/assets/images/menu_ayam_bakar_1797083555054.jpg"
            ),
            new SampleMenu(
                    "Nasi Goreng Spesial",
                    "Nasi goreng rempah gurih dengan telur mata sapi, kerupuk renyah, dan acar segar.",
                    "Makanan Utama",
                    13000,
                    "/src/assets/images/menu_nasi_goreng_1797083555929.jpg"
            ),
            new SampleMenu(
                    "Soto Ayam",
                    "Soto kuah kuning hangat dengan suwiran ayam kampung, telur rebus, bihun, dan seledri.",
                    "Kuah & Hangat",
                    12000,
                    "/src/assets/images/menu_soto_ayam_1797083556153.jpg"
            ),
            new SampleMenu(
                    "Mie Ayam",
                    "Mie kenyal dengan topping ayam kecap jamur, sawi hijau rebus, dan pangsit goreng.",
                    "Mie & Bakmi",
                    12000,
                    "/src/assets/images/menu_mie_ayam_1797083555092.jpg"
            ),
            new SampleMenu(
                    "Nasi Rendang Sapi",
                    "Daging sapi empuk bumbu rendang Minang otentik dengan daun singkong dan sambal ijo.",
                    "Menu Spesial",
                    18000,
                    "/src/assets/images/menu_rendang_sapi_1797083556587.jpg"
            )
    );

    private static final List<SampleStudent> SAMPLE_STUDENTS = List.of(
            new SampleStudent("11S23001", "Budi Santoso", PRODI_INFORMATIKA),
            new SampleStudent("11S23002", "Citra Angelina", PRODI_SISTEM_INFORMASI),
            new SampleStudent("11S23003", "Daniel Pratama", PRODI_INFORMATIKA),
            new SampleStudent("11S23004", "Eka Putri", "Teknik Elektro"),
            new SampleStudent("11S23005", "Fahri Ramadhan", "Manajemen Rekayasa"),
            new SampleStudent("11S23006", "Grace Hutabarat", PRODI_INFORMATIKA),
            new SampleStudent("11S23007", "Hendra Simanjuntak", "Teknologi Informasi"),
            new SampleStudent("11S23008", "Indah Tambunan", PRODI_SISTEM_INFORMASI),
            new SampleStudent("11S23009", "Joshua Siregar", PRODI_INFORMATIKA),
            new SampleStudent("11S23010", "Kevin Pasaribu", "Teknik Bioproses"),
            new SampleStudent("11S23011", "Lestari Sitorus", PRODI_SISTEM_INFORMASI),
            new SampleStudent("11S23012", "Michael Nababan", PRODI_INFORMATIKA)
    );

    private static final int[][] DAILY_DISTRIBUTION_PATTERN = {
            {0, 0, 1, 2, 0, 1, 3, 2, 4},
            {0, 1, 1, 0, 2, 3, 0, 4, 1, 2},
            {1, 0, 2, 2, 0, 3, 1, 4},
            {0, 0, 1, 2, 0, 1, 3, 4, 0, 2, 1},
            {0, 1, 2, 0, 1, 3, 0, 2, 4, 1},
            {0, 1, 2, 0, 3, 1, 0, 2},
            {0, 1, 2, 0, 1, 0, 2, 3, 0}
    };

    private final MenuRepository menuRepo;
    private final DailyMenuRepository dailyMenuRepo;
    private final UserRepository userRepo;
    private final StudentRepository studentRepo;
    private final MenuSelectionRepository selectionRepo;
    private final SelectionPeriodRepository periodRepo;
    private final SystemSettingsRepository settingsRepo;
    private final AuthUseCase.PasswordHasher passwordHasher;
    private final Supplier<String> adminPasscodeProvider;

    private boolean seededDone = false;

    /** Kumpulan repository yang dibutuhkan proses seed. */
    public record Repositories(
            MenuRepository menuRepo,
            DailyMenuRepository dailyMenuRepo,
            UserRepository userRepo,
            StudentRepository studentRepo,
            MenuSelectionRepository selectionRepo,
            SelectionPeriodRepository periodRepo,
            SystemSettingsRepository settingsRepo
    ) {
    }

    public SeedUseCase(
            Repositories repositories,
            AuthUseCase.PasswordHasher passwordHasher,
            Supplier<String> adminPasscodeProvider
    ) {
        this.menuRepo = repositories.menuRepo();
        this.dailyMenuRepo = repositories.dailyMenuRepo();
        this.userRepo = repositories.userRepo();
        this.studentRepo = repositories.studentRepo();
        this.selectionRepo = repositories.selectionRepo();
        this.periodRepo = repositories.periodRepo();
        this.settingsRepo = repositories.settingsRepo();
        this.passwordHasher = passwordHasher;
        this.adminPasscodeProvider = adminPasscodeProvider;
    }

    public synchronized void ensureSeeded() {
        if (seededDone) {
            return;
        }
        runSeed();
    }

    private void runSeed() {
        long adminCount = userRepo.countByRole(UserRole.ADMIN);
        if (adminCount == 0) {
            String configured = adminPasscodeProvider.get();
            String initialPassword = configured == null || configured.trim().isEmpty()
                    ? "admin123"
                    : configured.trim();
            String passwordHash = passwordHasher.hash(initialPassword);

            userRepo.findByEmailOrUsername("admin").ifPresentOrElse(
                    existingAdmin -> userRepo.update(new UserEntity(
                            existingAdmin.id(),
                            existingAdmin.uid(),
                            existingAdmin.nama(),
                            existingAdmin.username(),
                            existingAdmin.email(),
                            passwordHash,
                            UserRole.ADMIN,
                            existingAdmin.createdAt()
                    )),
                    () -> userRepo.save(new UserEntity(
                            0,
                            null,
                            "Admin Kantin",
                            "admin",
                            "admin@itdel.ac.id",
                            passwordHash,
                            UserRole.ADMIN,
                            null
                    ))
            );
        }

        List<MenuEntity> existingMenus = menuRepo.findAll();
        if (!existingMenus.isEmpty()) {
            seededDone = true;
            return;
        }

        settingsRepo.setMany(Map.of(
                "campus_name", "Institut Teknologi Del",
                "default_waktu_mulai", "06:00",
                "default_waktu_selesai", "22:00",
                "canteen_slogan", "Kantin lebih teratur, kampus lebih nyaman"
        ));

        List<MenuEntity> createdMenus = new ArrayList<>();
        for (SampleMenu sample : SAMPLE_MENUS) {
            createdMenus.add(menuRepo.save(new MenuEntity(
                    0,
                    sample.namaMenu(),
                    sample.deskripsi(),
                    sample.kategori(),
                    sample.harga(),
                    sample.foto(),
                    AvailabilityStatus.TERSEDIA,
                    null
            )));
        }

        List<StudentEntity> createdStudents = new ArrayList<>();
        for (SampleStudent sample : SAMPLE_STUDENTS) {
            String slug = sample.nim().toLowerCase();

            UserEntity user = userRepo.findByEmailOrUsername(slug).orElseGet(() ->
                    userRepo.save(new UserEntity(
                            0,
                            null,
                            sample.nama(),
                            slug,
                            slug + "@students.del.ac.id",
                            passwordHasher.hash("mahasiswa123"),
                            UserRole.STUDENT,
                            null
                    )));

            StudentEntity student = studentRepo.findByUserId(user.id()).orElseGet(() ->
                    studentRepo.save(new StudentEntity(
                            0,
                            user.id(),
                            sample.nim(),
                            sample.nama(),
                            sample.prodi(),
                            null
                    )));

            createdStudents.add(student);
        }

        String today = DomainDateUtils.getTodayWIB();
        periodRepo.upsertPeriod(new SelectionPeriodRepository.PeriodData(
                today, "06:00", "22:00", PeriodStatus.OPEN));

        for (int dayOffset = -6; dayOffset <= 0; dayOffset++) {
            String dateStr = DomainDateUtils.shiftDate(today, dayOffset);
            List<DailyMenuEntity> dailyMenusForDate = new ArrayList<>();

            for (MenuEntity menu : createdMenus) {
                dailyMenusForDate.add(dailyMenuRepo.upsertDailyMenu(
                        menu.id(), dateStr, DailyMenuStatus.AKTIF));
            }

            int[] pattern = DAILY_DISTRIBUTION_PATTERN[dayOffset + 6];
            for (int idx = 0; idx < pattern.length && idx < createdStudents.size(); idx++) {
                int menuIdx = pattern[idx] % dailyMenusForDate.size();
                selectionRepo.upsertSelection(new MenuSelectionRepository.SelectionData(
                        createdStudents.get(idx).id(),
                        dailyMenusForDate.get(menuIdx).id(),
                        dateStr
                ));
            }
        }

        seededDone = true;
    }

    private record SampleMenu(
            String namaMenu,
            String deskripsi,
            String kategori,
            int harga,
            String foto
    ) {
    }

    private record SampleStudent(String nim, String nama, String prodi) {
    }
}
