package com.sportmate.backend.geography.infrastructure.persistence.projection;

/**
 * Represents a geographical search result obtained from persistence.
 */
public interface GeographySearchProjection {

    Long getMunicipalityId();

    String getMunicipalityCode();

    String getMunicipalityName();

    Long getLocalityId();

    String getLocalityCode();

    String getLocalityName();

    String getLocalityKind();

    String getParentLocalityName();

    Long getProvinceId();

    String getProvinceName();

    Long getAutonomousCommunityId();

    String getAutonomousCommunityName();

    Long getCountryId();

    String getCountryName();

    String getPostalCodes();
}