package com.sportmate.backend.geography.infrastructure.persistence.repository;

import com.sportmate.backend.geography.application.dto.GeographyOptionDto;
import com.sportmate.backend.geography.application.dto.LocalityOptionDto;
import com.sportmate.backend.geography.infrastructure.persistence.entity.MunicipalityEntity;
import com.sportmate.backend.geography.infrastructure.persistence.projection.GeographySearchProjection;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Provides read-only access to the geographical catalogue.
 */
public interface GeographyRepository
        extends Repository<MunicipalityEntity, Long> {

    @Query(GeographyQueryConstant.FIND_COUNTRIES)
    List<GeographyOptionDto> findCountries();

    @Query(GeographyQueryConstant.FIND_COMMUNITIES)
    List<GeographyOptionDto> findCommunities();

    @Query(GeographyQueryConstant.FIND_PROVINCES)
    List<GeographyOptionDto> findProvinces(
            @Param(GeographyQueryConstant.COMMUNITY_ID_PARAMETER) Long communityId
    );

    @Query(GeographyQueryConstant.FIND_MUNICIPALITIES)
    List<GeographyOptionDto> findMunicipalities(
            @Param(GeographyQueryConstant.PROVINCE_ID_PARAMETER) Long provinceId
    );

    @Query(GeographyQueryConstant.FIND_LOCALITIES)
    List<LocalityOptionDto> findLocalities(
            @Param(GeographyQueryConstant.MUNICIPALITY_ID_PARAMETER) Long municipalityId
    );

    @Query(GeographyQueryConstant.FIND_LOCALITY_POSTAL_CODES)
    List<String> findLocalityPostalCodes(
            @Param(GeographyQueryConstant.LOCALITY_ID_PARAMETER) Long localityId
    );

    @Query(GeographyQueryConstant.FIND_MUNICIPALITY_POSTAL_CODES)
    List<String> findMunicipalityPostalCodes(
            @Param(GeographyQueryConstant.MUNICIPALITY_ID_PARAMETER) Long municipalityId
    );

    @Query(
            value = GeographyQueryConstant.SEARCH,
            nativeQuery = GeographyQueryConstant.NATIVE_QUERY
    )
    List<GeographySearchProjection> search(
            @Param(GeographyQueryConstant.QUERY_PARAMETER) String query,
            @Param(GeographyQueryConstant.POSTAL_PARAMETER) boolean isPostal,
            @Param(GeographyQueryConstant.MUNICIPALITY_ID_PARAMETER) Long municipalityId,
            @Param(GeographyQueryConstant.LIMIT_PARAMETER) int limit,
            @Param(GeographyQueryConstant.OFFSET_PARAMETER) long offset
    );
}
