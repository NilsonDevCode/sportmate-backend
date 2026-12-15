package com.sportmate.backend.geography.constant;

/**
 * Defines catalogue fixtures shared by geographical tests.
 */
public final class GeographyFixtureConstant {

    public static final long ELCHE_ID = 3_065L;
    public static final long ALICANTE_ID = 3_014L;
    public static final long EL_ALTET_ID = 3_065_000_400L;
    public static final String EL_ALTET_POSTAL_CODE = "03195";
    public static final String ELCHE_POSTAL_CODE = "03201";
    public static final String EL_ALTET_NAME = "El Altet";
    public static final String BALSARES_NAME = "Els Bassars / Balsares";
    public static final String ARENALES_NAME = "Los Arenales del Sol";
    public static final int EXPECTED_COUNTRIES = 1;
    public static final int EXPECTED_COMMUNITIES = 19;
    public static final int EXPECTED_SHARED_POSTAL_LOCALITIES = 3;

    public static final String ALGOROS_NAME = "Algorós";
    public static final String ALTET_ALIAS = "L'Altet";

    private GeographyFixtureConstant() {
        // no-op
    }
}
