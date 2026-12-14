package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AdminSelectionsOverview;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuSelectionEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionPeriodEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;
import org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.ForbiddenException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.ValidationException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.DailyMenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuSelectionRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SelectionPeriodRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SelectionUseCaseTest {

    @Mock
    private MenuSelectionRepository selectionRepo;

    @Mock
    private DailyMenuRepository dailyMenuRepo;

    @Mock
    private MenuRepository menuRepo;

    @Mock
    private StudentRepository studentRepo;

    @Mock
    private SelectionPeriodRepository periodRepo;

    @Mock
    private SystemSettingsRepository settingsRepo;

    private SelectionUseCase useCase;
    private final String today = DomainDateUtils.getTodayWIB();

    @BeforeEach
    void setUp() {
        useCase = new SelectionUseCase(
                selectionRepo, dailyMenuRepo, menuRepo, studentRepo, periodRepo, settingsRepo);
    }

    @Test
    void getOrInitPeriodCreatesDefaultPeriodFromSettings() {
        when(periodRepo.findByDate(today)).thenReturn(Optional.empty());
        when(settingsRepo.getAll()).thenReturn(Map.of(
                "default_waktu_mulai", "07:00",
                "default_waktu_selesai", "20:00"));
        SelectionPeriodEntity created = period(1L, today, "07:00", "20:00", PeriodStatus.OPEN);
        when(periodRepo.upsertPeriod(any(SelectionPeriodRepository.PeriodData.class)))
                .thenReturn(created);

        SelectionPeriodEntity result = useCase.getOrInitPeriod(null);

        assertThat(result).isSameAs(created);
        verify(settingsRepo).getAll();
    }

    @Test
    void getOrInitPeriodFallsBackToDefaultTimes() {
        when(periodRepo.findByDate(today)).thenReturn(Optional.empty());
        when(settingsRepo.getAll()).thenReturn(Map.of());
        when(periodRepo.upsertPeriod(any(SelectionPeriodRepository.PeriodData.class)))
                .thenReturn(period(1L, today, "06:00", "22:00", PeriodStatus.OPEN));

        SelectionPeriodEntity result = useCase.getOrInitPeriod(today);

        assertThat(result.waktuMulai()).isEqualTo("06:00");
        assertThat(result.waktuSelesai()).isEqualTo("22:00");
    }

    @Test
    void getOrInitPeriodReturnsExistingPeriod() {
        SelectionPeriodEntity existing = period(2L, today, "06:00", "11:30", PeriodStatus.OPEN);
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(existing));

        assertThat(useCase.getOrInitPeriod(today)).isSameAs(existing);
        verify(periodRepo, never()).upsertPeriod(any());
    }

    @Test
    void updatePeriodValidatesDateAndTimes() {
        assertThatThrownBy(() -> useCase.updatePeriod("13-12-2026", "06:00", "22:00",
                PeriodStatus.OPEN))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("tanggal");

        assertThatThrownBy(() -> useCase.updatePeriod(today, "06.00", "22:00",
                PeriodStatus.OPEN))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("HH:MM");

        assertThatThrownBy(() -> useCase.updatePeriod(today, "22:00", "06:00",
                PeriodStatus.OPEN))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("lebih besar");
    }

    @Test
    void updatePeriodPersistsValidData() {
        SelectionPeriodEntity updated = period(3L, today, "06:00", "11:30", PeriodStatus.CLOSED);
        when(periodRepo.upsertPeriod(any(SelectionPeriodRepository.PeriodData.class)))
                .thenReturn(updated);

        assertThat(useCase.updatePeriod(today, "06:00", "11:30", PeriodStatus.CLOSED))
                .isSameAs(updated);
    }

    @Test
    void selectMenuRejectsNonTodayDate() {
        assertThatThrownBy(() -> useCase.selectMenuForStudent(1L, 1L, "2020-01-01"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("hari ini");
    }

    @Test
    void selectMenuRejectsUnknownStudent() {
        when(studentRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.selectMenuForStudent(99L, 1L, today))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void selectMenuRejectsClosedPeriod() {
        when(studentRepo.findById(1L)).thenReturn(Optional.of(student(1L)));
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(
                period(1L, today, "00:00", "23:59", PeriodStatus.CLOSED)));

        assertThatThrownBy(() -> useCase.selectMenuForStudent(1L, 1L, today))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("ditutup");
    }

    @Test
    void selectMenuRejectsOutsideTimeWindow() {
        when(studentRepo.findById(1L)).thenReturn(Optional.of(student(1L)));
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(
                period(1L, today, "00:00", "00:00", PeriodStatus.OPEN)));

        assertThatThrownBy(() -> useCase.selectMenuForStudent(1L, 1L, today))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("dibuka pukul");
    }

    @Test
    void selectMenuRejectsUnknownDailyMenu() {
        when(studentRepo.findById(1L)).thenReturn(Optional.of(student(1L)));
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(openAllDay(today)));
        when(dailyMenuRepo.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.selectMenuForStudent(1L, 5L, today))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void selectMenuRejectsDailyMenuFromAnotherDate() {
        when(studentRepo.findById(1L)).thenReturn(Optional.of(student(1L)));
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(openAllDay(today)));
        when(dailyMenuRepo.findById(5L)).thenReturn(Optional.of(
                new DailyMenuEntity(5L, 2L, "2020-01-01", DailyMenuStatus.AKTIF)));

        assertThatThrownBy(() -> useCase.selectMenuForStudent(1L, 5L, today))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void selectMenuRejectsInactiveDailyMenu() {
        when(studentRepo.findById(1L)).thenReturn(Optional.of(student(1L)));
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(openAllDay(today)));
        when(dailyMenuRepo.findById(5L)).thenReturn(Optional.of(
                new DailyMenuEntity(5L, 2L, today, DailyMenuStatus.NONAKTIF)));

        assertThatThrownBy(() -> useCase.selectMenuForStudent(1L, 5L, today))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("tidak aktif");
    }

    @Test
    void selectMenuRejectsSoldOutMenu() {
        when(studentRepo.findById(1L)).thenReturn(Optional.of(student(1L)));
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(openAllDay(today)));
        when(dailyMenuRepo.findById(5L)).thenReturn(Optional.of(
                new DailyMenuEntity(5L, 2L, today, DailyMenuStatus.AKTIF)));
        when(menuRepo.findById(2L)).thenReturn(Optional.of(menu(2L, AvailabilityStatus.HABIS)));

        assertThatThrownBy(() -> useCase.selectMenuForStudent(1L, 5L, today))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("tidak tersedia");
    }

    @Test
    void selectMenuStoresValidSelection() {
        when(studentRepo.findById(1L)).thenReturn(Optional.of(student(1L)));
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(openAllDay(today)));
        when(dailyMenuRepo.findById(5L)).thenReturn(Optional.of(
                new DailyMenuEntity(5L, 2L, today, DailyMenuStatus.AKTIF)));
        when(menuRepo.findById(2L)).thenReturn(Optional.of(menu(2L, AvailabilityStatus.TERSEDIA)));
        MenuSelectionEntity saved = new MenuSelectionEntity(7L, 1L, 5L, today,
                "TERKONFIRMASI", Instant.now(), Instant.now());
        when(selectionRepo.upsertSelection(any(MenuSelectionRepository.SelectionData.class)))
                .thenReturn(saved);

        assertThat(useCase.selectMenuForStudent(1L, 5L, null)).isSameAs(saved);
    }

    @Test
    void studentStateSeparatesTodaySelectionFromHistory() {
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(openAllDay(today)));
        SelectionRecordDetail todayRecord = detail(1L, 1L, today, "Nasi Ayam");
        SelectionRecordDetail oldRecord = detail(2L, 1L, "2026-01-01", "Soto Ayam");
        when(selectionRepo.findDetailsByStudent(1L))
                .thenReturn(List.of(todayRecord, oldRecord));

        SelectionUseCase.StudentTodayState state = useCase.getStudentTodayAndHistory(1L);

        assertThat(state.today()).isEqualTo(today);
        assertThat(state.todaySelection()).isSameAs(todayRecord);
        assertThat(state.history()).hasSize(2);
    }

    @Test
    void adminOverviewListsSelectedAndUnselectedStudents() {
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(openAllDay(today)));
        SelectionRecordDetail selectionRecord = detail(1L, 1L, today, "Nasi Ayam");
        when(selectionRepo.findDetailsByDate(today)).thenReturn(List.of(selectionRecord));
        when(studentRepo.findAll()).thenReturn(List.of(
                student(1L, "11S23001", "Andi"),
                student(2L, "11S23002", "Budi")));

        AdminSelectionsOverview overview = useCase.getAdminSelectionsOverview(today, null);

        assertThat(overview.selected()).hasSize(1);
        assertThat(overview.unselectedStudents()).hasSize(1);
        assertThat(overview.unselectedStudents().get(0).nama()).isEqualTo("Budi");
    }

    @Test
    void adminOverviewFiltersBySearchTerm() {
        when(periodRepo.findByDate(today)).thenReturn(Optional.of(openAllDay(today)));
        SelectionRecordDetail andi = detail(1L, 1L, today, "Nasi Ayam");
        SelectionRecordDetail budi = detail(2L, 2L, today, "Soto Ayam");
        when(selectionRepo.findDetailsByDate(today)).thenReturn(List.of(andi, budi));
        when(studentRepo.findAll()).thenReturn(List.of(
                student(1L, "11S23001", "Andi"),
                student(2L, "11S23002", "Budi"),
                student(3L, "11S23003", "Citra")));

        AdminSelectionsOverview overview = useCase.getAdminSelectionsOverview(today, "budi");

        assertThat(overview.selected()).extracting(SelectionRecordDetail::studentName)
                .containsExactly("Budi");
        assertThat(overview.unselectedStudents()).isEmpty();
    }

    @Test
    void historyDelegatesToRepositoryWithFilter() {
        MenuSelectionRepository.HistoryFilter filter =
                new MenuSelectionRepository.HistoryFilter("2026-01-01", "2026-01-31", 2L, "andi");
        when(selectionRepo.findDetailsRange(filter)).thenReturn(List.of());

        assertThat(useCase.getHistory("2026-01-01", "2026-01-31", 2L, "andi")).isEmpty();
        verify(selectionRepo).findDetailsRange(filter);
    }

    private static SelectionPeriodEntity openAllDay(String tanggal) {
        return period(1L, tanggal, "00:00", "23:59", PeriodStatus.OPEN);
    }

    private static SelectionPeriodEntity period(long id, String tanggal, String start,
                                                String end, PeriodStatus status) {
        return new SelectionPeriodEntity(id, tanggal, start, end, status, Instant.now());
    }

    private static StudentEntity student(long id) {
        return student(id, "11S2300" + id, "Mahasiswa " + id);
    }

    private static StudentEntity student(long id, String nim, String nama) {
        return new StudentEntity(id, id * 10, nim, nama, "Informatika", Instant.now());
    }

    private static MenuEntity menu(long id, AvailabilityStatus status) {
        return new MenuEntity(id, "Menu " + id, "Deskripsi", "Makanan Utama", 15000,
                "/src/assets/images/menu_ayam_bakar_1797083555054.jpg", status, Instant.now());
    }

    private static SelectionRecordDetail detail(long id, long studentId, String tanggal,
                                                String namaMenu) {
        return new SelectionRecordDetail(id, studentId, "11S2300" + studentId,
                studentId == 1L ? "Andi" : "Budi", "Informatika", 10L + id, id,
                namaMenu, 15000, "/foto.jpg", tanggal, "TERKONFIRMASI",
                Instant.now(), Instant.now());
    }
}
