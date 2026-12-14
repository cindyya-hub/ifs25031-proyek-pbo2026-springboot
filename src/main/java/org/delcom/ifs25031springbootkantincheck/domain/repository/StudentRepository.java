package org.delcom.ifs25031springbootkantincheck.domain.repository;

import org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity;

import java.util.Optional;

public interface StudentRepository extends IRepository<StudentEntity, Long> {

    Optional<StudentEntity> findByUserId(long userId);

    Optional<StudentEntity> findByNim(String nim);

    long countAll();

    StudentEntity save(StudentEntity entity);

    StudentEntity update(StudentEntity entity);
}
