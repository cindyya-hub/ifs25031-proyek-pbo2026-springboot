package org.delcom.ifs25031springbootkantincheck.domain.repository;

import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionPeriodEntity;

import java.util.Optional;

public interface SelectionPeriodRepository {

    Optional<SelectionPeriodEntity> findByDate(String tanggal);

    SelectionPeriodEntity upsertPeriod(PeriodData data);

    record PeriodData(String tanggal, String waktuMulai, String waktuSelesai, PeriodStatus status) {
    }
}
