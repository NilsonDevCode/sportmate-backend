package com.sportmate.backend.geography.application.service;

import com.sportmate.backend.geography.constant.GeographyFixtureConstant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies geographical search text normalization.
 */
class GeographySearchNormalizerTest {

    private static final String NORMALIZED_ALTET_NAME = "el altet";
    private static final String UPPERCASE_ALTET_NAME = "EL ALTET";
    private static final String NORMALIZED_ALGOROS_NAME = "algoros";
    private static final String NORMALIZED_ALTET_ALIAS = "l altet";
    private static final String ALTET_NAME_WITH_SPACES = "  El    Altet  ";
    private static final String NORMALIZED_COMPOUND_NAME = "elx elche";
    private static final String COMPOUND_NAME = "Elx/Elche";
    private static final String EMPTY_TEXT = "";
    private static final String UNSUPPORTED_CHARACTERS = "!!!";

    private final GeographySearchNormalizer normalizer =
            new GeographySearchNormalizer();

    @Test
    void normalizesUppercaseText() {
        assertEquals(
                NORMALIZED_ALTET_NAME,
                normalizer.normalize(UPPERCASE_ALTET_NAME)
        );
    }

    @Test
    void removesDiacritics() {
        assertEquals(
                NORMALIZED_ALGOROS_NAME,
                normalizer.normalize(GeographyFixtureConstant.ALGOROS_NAME)
        );
    }

    @Test
    void normalizesAlternativeNames() {
        assertEquals(
                NORMALIZED_ALTET_ALIAS,
                normalizer.normalize(GeographyFixtureConstant.ALTET_ALIAS)
        );
    }

    @Test
    void normalizesMultipleSpaces() {
        assertEquals(
                NORMALIZED_ALTET_NAME,
                normalizer.normalize(ALTET_NAME_WITH_SPACES)
        );
    }

    @Test
    void normalizesCompoundNames() {
        assertEquals(
                NORMALIZED_COMPOUND_NAME,
                normalizer.normalize(COMPOUND_NAME)
        );
    }

    @Test
    void preservesPostalCodeLeadingZero() {
        assertEquals(
                GeographyFixtureConstant.EL_ALTET_POSTAL_CODE,
                normalizer.normalize(GeographyFixtureConstant.EL_ALTET_POSTAL_CODE)
        );
    }

    @Test
    void removesUnsupportedCharacters() {
        assertEquals(
                EMPTY_TEXT,
                normalizer.normalize(UNSUPPORTED_CHARACTERS)
        );
    }
}
