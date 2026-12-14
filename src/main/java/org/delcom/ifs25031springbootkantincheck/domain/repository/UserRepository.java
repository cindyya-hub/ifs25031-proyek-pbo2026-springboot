package org.delcom.ifs25031springbootkantincheck.domain.repository;

import org.delcom.ifs25031springbootkantincheck.domain.entity.UserEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;

import java.util.Optional;

public interface UserRepository extends IRepository<UserEntity, Long> {

    Optional<UserEntity> findByEmailOrUsername(String identifier);

    Optional<UserEntity> findByUid(String uid);

    long countByRole(UserRole role);

    UserEntity save(UserEntity entity);

    UserEntity upsertGoogleUser(GoogleUserData data);

    UserEntity update(UserEntity entity);

    record GoogleUserData(String uid, String email, String nama, String username, UserRole role) {
    }
}
