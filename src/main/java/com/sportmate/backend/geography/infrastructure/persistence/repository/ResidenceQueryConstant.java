package com.sportmate.backend.geography.infrastructure.persistence.repository;

/**
 * Defines geographical residence validation queries.
 */
final class ResidenceQueryConstant {

    static final String POSTAL_CODE_PARAMETER = "postalCode";

    static final String COUNT_LOCALITY_BY_MUNICIPALITY =
            "SELECT COUNT(l) " +
                    "FROM LocalityEntity l " +
                    "WHERE l.id = :" +
                    GeographyQueryConstant.LOCALITY_ID_PARAMETER + " " +
                    "AND l.municipalityId = :" +
                    GeographyQueryConstant.MUNICIPALITY_ID_PARAMETER;

    static final String COUNT_POSTAL_CODE_BY_MUNICIPALITY =
            "SELECT COUNT(p) " +
                    "FROM LocalityPostalCodeEntity p " +
                    "WHERE p.municipalityId = :" +
                    GeographyQueryConstant.MUNICIPALITY_ID_PARAMETER + " " +
                    "AND p.postalCode = :" +
                    POSTAL_CODE_PARAMETER;

    static final String COUNT_POSTAL_CODE_BY_LOCALITY =
            "SELECT COUNT(p) " +
                    "FROM LocalityPostalCodeEntity p " +
                    "WHERE p.municipalityId = :" +
                    GeographyQueryConstant.MUNICIPALITY_ID_PARAMETER + " " +
                    "AND p.postalCode = :" +
                    POSTAL_CODE_PARAMETER + " " +
                    "AND (p.localityId = :" +
                    GeographyQueryConstant.LOCALITY_ID_PARAMETER + " " +
                    "OR p.localityId IS NULL)";

    private ResidenceQueryConstant() {
        // no-op
    }
}