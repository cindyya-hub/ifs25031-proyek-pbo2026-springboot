package org.delcom.ifs25031springbootkantincheck.usecase;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AdminSelectionsOverview;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuSelectionEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionPeriodEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;
import org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UnselectedStudent;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.ForbiddenException;
import org.delcom.ifs25031springbootkantincheck.domain.exception.ValidationException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.DailyMenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuSelectionRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SelectionPeriodRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class SelectionUseCase {

    private final MenuSelectionRepository selectionRepo;
    private final DailyMenuRepository dailyMenuRepo;
    private final MenuRepository menuRepo;
    private final StudentRepository studentRepo;
    private final SelectionPeriodRepository periodRepo;
    private final SystemSettingsRepository settingsRepo;

    public SelectionUseCase(
            MenuSelectionRepository selectionRepo,
            DailyMenuRepository dailyMenuRepo,
            MenuRepository menuRepo,
            StudentRepository studentRepo,
            SelectionPeriodRepository periodRepo,
            SystemSettingsRepository settingsRepo
    ) {
        this.selectionRepo = selectionRepo;
        this.dailyMenuRepo = dailyMenuRepo;
        this.menuRepo = menuRepo;
        this.studentRepo = studentRepo;
        this.periodRepo = periodRepo;
        this.settingsRepo = settingsRepo;
    }

    public SelectionPeriodEntity getOrInitPeriod(String tanggal) {
        String targetDate = tanggal == null || tanggal.isBlank()
                ? DomainDateUtils.getTodayWIB()
                : tanggal.trim();

        return periodRepo.findByDate(targetDate).orElseGet(() -> {
            Map<String, String> settings = settingsRepo.getAll();
            String defaultStart = settings.getOrDefault("default_waktu_mulai", "06:00");
            String defaultEnd = settings.getOrDefault("default_waktu_selesai", "22:00");
            return periodRepo.upsertPeriod(new SelectionPeriodRepository.PeriodData(
                    targetDate, defaultStart, defaultEnd, PeriodStatus.OPEN));
        });
    }

    public SelectionPeriodEntity updatePeriod(
            String tanggal,
            String waktuMulai,
            String waktuSelesai,
            PeriodStatus status
    ) {
        if (tanggal == null || !tanggal.matches("\\d{4}-\\d{2}-\\d{2}")) {
            throw new ValidationException("Format tanggal tidak valid.");
        }
        if (waktuMulai == null || !waktuMulai.matches("\\d{2}:\\d{2}")
                || waktuSelesai == null || !waktuSelesai.matches("\\d{2}:\\d{2}")) {
            throw new ValidationException("Format jam harus HH:MM.");
        }
        if (waktuMulai.compareTo(waktuSelesai) >= 0) {
            throw new ValidationException(
                    "Waktu selesai harus lebih besar dari waktu mulai.");
        }
        return periodRepo.upsertPeriod(new SelectionPeriodRepository.PeriodData(
                tanggal, waktuMulai, waktuSelesai, status));
    }

    public MenuSelectionEntity selectMenuForStudent(
            long studentId,
            long dailyMenuId,
            String tanggal
    ) {
        String targetDate = tanggal == null || tanggal.isBlank()
                ? DomainDateUtils.getTodayWIB()
                : tanggal.trim();
        String today = DomainDateUtils.getTodayWIB();

        if (!targetDate.equals(today)) {
            throw new ValidationException(
                    "Pemilihan menu hanya dapat dilakukan untuk hari ini.");
        }

        StudentEntity student = studentRepo.findById(studentId)
                .orElseThrow(() -> new EntityNotFoundException("Mahasiswa", studentId));

        SelectionPeriodEntity period = getOrInitPeriod(targetDate);
        if (period.status() != PeriodStatus.OPEN) {
            throw new ForbiddenException(
                    "Periode pemilihan menu hari ini telah ditutup oleh Admin.");
        }

        String nowTime = DomainDateUtils.getCurrentTimeWIB();
        if (nowTime.compareTo(period.waktuMulai()) < 0
                || nowTime.compareTo(period.waktuSelesai()) > 0) {
            throw new ForbiddenException(
                    "Pemilihan menu hanya dibuka pukul " + period.waktuMulai()
                            + " – " + period.waktuSelesai() + " WIB.");
        }

        DailyMenuEntity dailyMenu = dailyMenuRepo.findById(dailyMenuId)
                .orElseThrow(() -> new EntityNotFoundException("Menu Harian", dailyMenuId));
        if (!dailyMenu.tanggal().equals(targetDate)) {
            throw new EntityNotFoundException("Menu Harian", dailyMenuId);
        }
        if (dailyMenu.status() != DailyMenuStatus.AKTIF) {
            throw new ValidationException("Menu ini tidak aktif pada jadwal hari ini.");
        }

        MenuEntity menu = menuRepo.findById(dailyMenu.menuId())
                .orElseThrow(() -> new EntityNotFoundException("Menu", dailyMenu.menuId()));
        if (menu.statusKetersediaan() != org.delcom.ifs25031springbootkantincheck
                .domain.entity.AvailabilityStatus.TERSEDIA) {
            throw new ValidationException(
                    "Maaf, menu \"" + menu.namaMenu() + "\" sedang tidak tersedia (Habis).");
        }

        return selectionRepo.upsertSelection(new MenuSelectionRepository.SelectionData(
                student.id(), dailyMenu.id(), targetDate));
    }

    public StudentTodayState getStudentTodayAndHistory(long studentId) {
        String today = DomainDateUtils.getTodayWIB();
        SelectionPeriodEntity period = getOrInitPeriod(today);
        List<SelectionRecordDetail> history = selectionRepo.findDetailsByStudent(studentId);
        SelectionRecordDetail todaySelection = history.stream()
                .filter(item -> item.tanggal().equals(today))
                .findFirst()
                .orElse(null);

        return new StudentTodayState(today, period, todaySelection, history);
    }

    public AdminSelectionsOverview getAdminSelectionsOverview(String tanggal, String search) {
        String targetDate = tanggal == null || tanggal.isBlank()
                ? DomainDateUtils.getTodayWIB()
                : tanggal.trim();
        SelectionPeriodEntity period = getOrInitPeriod(targetDate);

        List<SelectionRecordDetail> allSelected = selectionRepo.findDetailsByDate(targetDate);
        List<StudentEntity> allStudents = studentRepo.findAll();

        Set<Long> selectedIds = new HashSet<>();
        for (SelectionRecordDetail selection : allSelected) {
            selectedIds.add(selection.studentId());
        }

        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        List<SelectionRecordDetail> selected = query.isEmpty()
                ? allSelected
                : allSelected.stream()
                .filter(item -> item.studentName().toLowerCase(Locale.ROOT).contains(query)
                        || item.nim().toLowerCase(Locale.ROOT).contains(query)
                        || item.namaMenu().toLowerCase(Locale.ROOT).contains(query))
                .toList();

        List<UnselectedStudent> unselectedStudents = allStudents.stream()
                .filter(student -> !selectedIds.contains(student.id()))
                .filter(student -> query.isEmpty()
                        || student.nama().toLowerCase(Locale.ROOT).contains(query)
                        || student.nim().toLowerCase(Locale.ROOT).contains(query))
                .map(student -> new UnselectedStudent(
                        student.id(), student.nim(), student.nama(), student.prodi()))
                .toList();

        return new AdminSelectionsOverview(
                targetDate, period, selected, unselectedStudents);
    }

    public List<SelectionRecordDetail> getHistory(
            String startDate,
            String endDate,
            Long menuId,
            String search
    ) {
        return selectionRepo.findDetailsRange(new MenuSelectionRepository.HistoryFilter(
                startDate, endDate, menuId, search));
    }

    public record StudentTodayState(
            String today,
            SelectionPeriodEntity period,
            SelectionRecordDetail todaySelection,
            List<SelectionRecordDetail> history
    ) {
    }
}
