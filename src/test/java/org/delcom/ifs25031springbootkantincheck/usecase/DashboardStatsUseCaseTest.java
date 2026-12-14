package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuWithDetails;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DashboardSummary;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionPeriodEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;
import org.delcom.ifs25031springbootkantincheck.domain.repository.DailyMenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuSelectionRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardStatsUseCaseTest {

    @Mock
    private DailyMenuRepository dailyMenuRepo;

    @Mock
    private MenuSelectionRepository selectionRepo;

    @Mock
    private StudentRepository studentRepo;

    @Mock
    private SelectionUseCase selectionUseCase;

    private DashboardStatsUseCase useCase;
    private final String today = DomainDateUtils.getTodayWIB();
    private final String yesterday = DomainDateUtils.shiftDate(today, -1);
    private final String weekStart = DomainDateUtils.shiftDate(today, -6);

    @BeforeEach
    void setUp() {
        useCase = new DashboardStatsUseCase(
                dailyMenuRepo, selectionRepo, studentRepo, selectionUseCase);
    }

    @Test
    void buildsSummaryWithDeltasDistributionAndTrend() {
        when(dailyMenuRepo.findByDateWithDetails(today)).thenReturn(List.of(
                dailyMenu(1L, 1L, DailyMenuStatus.AKTIF, AvailabilityStatus.TERSEDIA),
                dailyMenu(2L, 2L, DailyMenuStatus.AKTIF, AvailabilityStatus.HABIS),
                dailyMenu(3L, 3L, DailyMenuStatus.NONAKTIF, AvailabilityStatus.TERSEDIA)));

        SelectionRecordDetail first = detail(1L, 1L, 1L, "Nasi Ayam");
        SelectionRecordDetail second = detail(2L, 2L, 1L, "Nasi Ayam");
        SelectionRecordDetail third = detail(3L, 3L, 2L, "Soto Ayam");
        when(selectionRepo.findDetailsByDate(today)).thenReturn(List.of(first, second, third));
        when(selectionRepo.countByDate(yesterday)).thenReturn(2L);
        when(studentRepo.countAll()).thenReturn(10L);
        when(selectionUseCase.getOrInitPeriod(today))
                .thenReturn(period(today, "06:00", "22:00"));
        when(selectionRepo.getDailyCountsInRange(weekStart, today)).thenReturn(List.of(
                new MenuSelectionRepository.DailyMenuCount(today, 1L, "Nasi Ayam", 2),
                new MenuSelectionRepository.DailyMenuCount(today, 2L, "Soto Ayam", 1),
                new MenuSelectionRepository.DailyMenuCount(yesterday, 1L, "Nasi Ayam", 2)));

        DashboardSummary summary = useCase.getDashboardSummary(null);

        assertThat(summary.tanggal()).isEqualTo(today);
        assertThat(summary.stats().menuAktif()).isEqualTo(1);
        assertThat(summary.stats().pilihanHariIni()).isEqualTo(3);
        assertThat(summary.stats().belumMemilih()).isEqualTo(7);
        assertThat(summary.stats().totalMahasiswa()).isEqualTo(10);
        assertThat(summary.stats().menuTerpopuler()).isEqualTo("Nasi Ayam");
        assertThat(summary.stats().menuTerpopulerCount()).isEqualTo(2);
        assertThat(summary.stats().pilihanDeltaPercent()).isEqualTo(50);

        assertThat(summary.distribution()).hasSize(2);
        assertThat(summary.distribution().get(0).namaMenu()).isEqualTo("Nasi Ayam");
        assertThat(summary.distribution().get(0).percentage()).isEqualTo(66.7);
        assertThat(summary.distribution().get(1).percentage()).isEqualTo(33.3);

        assertThat(summary.recentSelections()).hasSize(3);
        assertThat(summary.weeklyTrend()).hasSize(7);
        assertThat(summary.weeklyTrend().get(6).tanggal()).isEqualTo(today);
        assertThat(summary.weeklyTrend().get(6).count()).isEqualTo(3);
        assertThat(summary.weeklyTrend().get(6).topMenu()).isEqualTo("Nasi Ayam");
    }

    @Test
    void handlesEmptyDayWithoutSelections() {
        when(dailyMenuRepo.findByDateWithDetails(today)).thenReturn(List.of());
        when(selectionRepo.findDetailsByDate(today)).thenReturn(List.of());
        when(selectionRepo.countByDate(yesterday)).thenReturn(0L);
        when(studentRepo.countAll()).thenReturn(0L);
        when(selectionUseCase.getOrInitPeriod(today))
                .thenReturn(period(today, "06:00", "22:00"));
        when(selectionRepo.getDailyCountsInRange(anyString(), anyString())).thenReturn(List.of());

        DashboardSummary summary = useCase.getDashboardSummary(today);

        assertThat(summary.stats().menuAktif()).isZero();
        assertThat(summary.stats().pilihanHariIni()).isZero();
        assertThat(summary.stats().pilihanDeltaPercent()).isZero();
        assertThat(summary.stats().belumMemilihDeltaPercent()).isZero();
        assertThat(summary.stats().menuTerpopuler()).isEqualTo("Belum Ada");
        assertThat(summary.distribution()).isEmpty();
        assertThat(summary.recentSelections()).isEmpty();
        assertThat(summary.weeklyTrend()).hasSize(7);
        assertThat(summary.weeklyTrend()).allMatch(item -> item.count() == 0);
        assertThat(summary.weeklyTrend()).allMatch(item -> "-".equals(item.topMenu()));
    }

    @Test
    void positiveSelectionDeltaWhenYesterdayHadNone() {
        when(dailyMenuRepo.findByDateWithDetails(today)).thenReturn(List.of());
        when(selectionRepo.findDetailsByDate(today))
                .thenReturn(List.of(detail(1L, 1L, 1L, "Nasi Ayam")));
        when(selectionRepo.countByDate(yesterday)).thenReturn(0L);
        when(studentRepo.countAll()).thenReturn(5L);
        when(selectionUseCase.getOrInitPeriod(today))
                .thenReturn(period(today, "06:00", "22:00"));
        when(selectionRepo.getDailyCountsInRange(anyString(), anyString())).thenReturn(List.of());

        DashboardSummary summary = useCase.getDashboardSummary(today);

        assertThat(summary.stats().pilihanDeltaPercent()).isEqualTo(100);
        assertThat(summary.stats().belumMemilih()).isEqualTo(4);
    }

    private static SelectionPeriodEntity period(String tanggal, String start, String end) {
        return new SelectionPeriodEntity(1L, tanggal, start, end, PeriodStatus.OPEN, Instant.now());
    }

    private static DailyMenuWithDetails dailyMenu(long dailyMenuId, long menuId,
                                                  DailyMenuStatus dailyStatus,
                                                  AvailabilityStatus availability) {
        return new DailyMenuWithDetails(dailyMenuId, menuId,
                DomainDateUtils.getTodayWIB(), dailyStatus, "Menu " + menuId, "Deskripsi",
                "Makanan Utama", 15000, "/foto.jpg", availability, 0);
    }

    private static SelectionRecordDetail detail(long id, long studentId, long menuId,
                                                String namaMenu) {
        return new SelectionRecordDetail(id, studentId, "11S2300" + studentId,
                "Mahasiswa " + studentId, "Informatika", 10L + id, menuId, namaMenu,
                15000, "/foto.jpg", DomainDateUtils.getTodayWIB(), "TERKONFIRMASI",
                Instant.now(), Instant.now());
    }
}
