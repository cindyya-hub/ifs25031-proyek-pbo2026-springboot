package org.delcom.ifs25031springbootkantincheck.domain.repository;

import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuSelectionEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;

import java.util.List;
import java.util.Optional;

public interface MenuSelectionRepository extends IRepository<MenuSelectionEntity, Long> {

    Optional<MenuSelectionEntity> findByStudentAndDate(long studentId, String tanggal);

    List<SelectionRecordDetail> findDetailsByDate(String tanggal);

    List<SelectionRecordDetail> findDetailsByStudent(long studentId);

    List<SelectionRecordDetail> findDetailsRange(HistoryFilter filter);

    MenuSelectionEntity upsertSelection(SelectionData data);

    long countByDate(String tanggal);

    List<DailyMenuCount> getDailyCountsInRange(String startDate, String endDate);

    MenuSelectionEntity save(MenuSelectionEntity entity);

    MenuSelectionEntity update(MenuSelectionEntity entity);

    record HistoryFilter(String startDate, String endDate, Long menuId, String search) {
    }

    record SelectionData(long studentId, long dailyMenuId, String tanggal) {
    }

    record DailyMenuCount(String tanggal, long menuId, String namaMenu, int count) {
    }
}
