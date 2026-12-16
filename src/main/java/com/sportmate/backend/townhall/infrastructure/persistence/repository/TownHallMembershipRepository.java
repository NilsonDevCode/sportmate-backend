package com.sportmate.backend.townhall.infrastructure.persistence.repository;

import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallMembershipEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Provides membership persistence for the future local provisioning workflow. */
public interface TownHallMembershipRepository extends JpaRepository<TownHallMembershipEntity, UUID> {

    Optional<TownHallMembershipEntity> findByUserId(UUID userId);

    List<TownHallMembershipEntity> findAllByTownHallIdOrderByUserId(UUID townHallId);

    @Query(TownHallQueryConstant.ACTIVE_MEMBERSHIP)
    Optional<TownHallMembershipEntity> findActiveByUserId(
            @Param(TownHallQueryConstant.USER_ID_PARAMETER) UUID userId);
}
