package org.delcom.ifs25031springbootkantincheck.domain.repository;

import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuWithDetails;

import java.util.List;
import java.util.Optional;

public interface DailyMenuRepository extends IRepository<DailyMenuEntity, Long> {

    Optional<DailyMenuEntity> findByMenuAndDate(long menuId, String tanggal);

    DailyMenuEntity upsertDailyMenu(long menuId, String tanggal, DailyMenuStatus status);

    List<DailyMenuWithDetails> findByDateWithDetails(String tanggal);

    DailyMenuEntity save(DailyMenuEntity entity);

    DailyMenuEntity update(DailyMenuEntity entity);
}
