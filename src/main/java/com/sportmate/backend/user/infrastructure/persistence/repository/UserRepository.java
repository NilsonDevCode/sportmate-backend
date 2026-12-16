package com.sportmate.backend.user.infrastructure.persistence.repository;

import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Provides persistence operations for registered users. */
public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    // Serializes user mutations without blocking foreign-key checks by the event transaction.
    @Query(value = UserLockQueryConstant.LOCK_BY_ID, nativeQuery = UserLockQueryConstant.NATIVE_QUERY)
    Optional<UserEntity> findLockedById(@Param(UserLockQueryConstant.ID_PARAMETER) UUID id);

    @Query(value = UserLockQueryConstant.LOCK_BY_EMAIL, nativeQuery = UserLockQueryConstant.NATIVE_QUERY)
    Optional<UserEntity> findLockedByEmail(@Param(UserLockQueryConstant.EMAIL_PARAMETER) String email);
}
