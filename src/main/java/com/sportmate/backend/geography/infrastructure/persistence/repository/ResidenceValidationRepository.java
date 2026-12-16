package com.sportmate.backend.geography.infrastructure.persistence.repository;

import com.sportmate.backend.geography.infrastructure.persistence.entity.MunicipalityEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Provides geographical residence validation operations.
 */
public interface ResidenceValidationRepository
        extends Repository<MunicipalityEntity, Long> {

    boolean existsById(Long id);

    @Query(ResidenceQueryConstant.COUNT_LOCALITY_BY_MUNICIPALITY)
    long countLocalityByMunicipality(
            @Param(GeographyQueryConstant.MUNICIPALITY_ID_PARAMETER)
            Long municipalityId,

            @Param(GeographyQueryConstant.LOCALITY_ID_PARAMETER)
            Long localityId
    );

    @Query(ResidenceQueryConstant.COUNT_POSTAL_CODE_BY_MUNICIPALITY)
    long countPostalCodeByMunicipality(
            @Param(GeographyQueryConstant.MUNICIPALITY_ID_PARAMETER)
            Long municipalityId,

            @Param(ResidenceQueryConstant.POSTAL_CODE_PARAMETER)
            String postalCode
    );

    @Query(ResidenceQueryConstant.COUNT_POSTAL_CODE_BY_LOCALITY)
    long countPostalCodeByLocality(
            @Param(GeographyQueryConstant.MUNICIPALITY_ID_PARAMETER)
            Long municipalityId,

            @Param(GeographyQueryConstant.LOCALITY_ID_PARAMETER)
            Long localityId,

            @Param(ResidenceQueryConstant.POSTAL_CODE_PARAMETER)
            String postalCode
    );
}