package com.sportmate.backend.townhall.infrastructure.persistence.repository;

import com.sportmate.backend.townhall.application.dto.MunicipalLocalityDto;
import com.sportmate.backend.townhall.application.dto.TownHallDto;
import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Provides persistence and read projections for municipal institutions. */
public interface TownHallRepository extends JpaRepository<TownHallEntity, UUID> {

    boolean existsByMunicipalityIdAndActiveTrue(Long municipalityId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TownHallEntity> findLockedById(UUID id);

    @Query(TownHallQueryConstant.MUNICIPAL_LOCALITIES)
    List<MunicipalLocalityDto> listMunicipalLocalities(
            @Param(TownHallQueryConstant.MUNICIPALITY_ID_PARAMETER) Long municipalityId);

    @Query(TownHallQueryConstant.ASSIGNED_LOCALITY)
    Optional<MunicipalLocalityDto> findMunicipalLocality(
            @Param(TownHallQueryConstant.MUNICIPALITY_ID_PARAMETER) Long municipalityId,
            @Param(TownHallQueryConstant.LOCALITY_ID_PARAMETER) Long localityId);

    @Query(TownHallQueryConstant.FIND_DETAILS)
    Optional<TownHallDto> findDetailsById(@Param(TownHallQueryConstant.TOWN_HALL_ID_PARAMETER) UUID id);

    @Query(TownHallQueryConstant.LIST_ACTIVE_DETAILS)
    List<TownHallDto> listActiveDetails();

    @Query(TownHallQueryConstant.LIST_ALL_DETAILS)
    List<TownHallDto> listAllDetails();
}
