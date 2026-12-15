package com.sportmate.backend.geography.application.mapper;

import com.sportmate.backend.geography.application.dto.GeographySearchResultDto;
import com.sportmate.backend.geography.constant.GeographySearchConstant;
import com.sportmate.backend.geography.infrastructure.persistence.projection.GeographySearchProjection;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Maps geographical persistence projections to response DTOs.
 */
@Component
public class GeographyMapper {

    private static final String MUNICIPALITY_TYPE = "MUNICIPALITY";
    private static final String LOCALITY_TYPE = "LOCALITY";

    public GeographySearchResultDto toDto(
            GeographySearchProjection projection
    ) {
        return new GeographySearchResultDto(
                resolveType(projection),
                projection.getMunicipalityId(),
                projection.getMunicipalityCode(),
                projection.getMunicipalityName(),
                projection.getLocalityId(),
                projection.getLocalityCode(),
                projection.getLocalityName(),
                projection.getLocalityKind(),
                projection.getParentLocalityName(),
                projection.getProvinceId(),
                projection.getProvinceName(),
                projection.getAutonomousCommunityId(),
                projection.getAutonomousCommunityName(),
                projection.getCountryId(),
                projection.getCountryName(),
                mapPostalCodes(projection.getPostalCodes())
        );
    }

    private String resolveType(GeographySearchProjection projection) {
        return projection.getLocalityId() == null
                ? MUNICIPALITY_TYPE
                : LOCALITY_TYPE;
    }

    private List<String> mapPostalCodes(String postalCodes) {
        if (postalCodes == null || postalCodes.isBlank()) {
            return List.of();
        }

        return List.of(postalCodes.split(GeographySearchConstant.POSTAL_CODE_SEPARATOR));
    }
}
