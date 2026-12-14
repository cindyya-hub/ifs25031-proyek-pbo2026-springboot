package org.delcom.ifs25031springbootkantincheck.domain.repository;

import java.util.List;
import java.util.Optional;

/**
 * Kontrak generik yang dipakai ulang oleh semua repository.
 */
public interface IRepository<T, K> {

    Optional<T> findById(K id);

    List<T> findAll();

    void delete(K id);
}
