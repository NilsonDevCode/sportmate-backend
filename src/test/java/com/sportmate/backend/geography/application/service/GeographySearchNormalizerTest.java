package com.sportmate.backend.geography.application.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies geographical search text normalization.
 */
class GeographySearchNormalizerTest {

    private final GeographySearchNormalizer normalizer =
            new GeographySearchNormalizer();

    @Test
    void normalizesUppercaseText() {
        assertEquals(
                "el altet",
                normalizer.normalize("EL ALTET")
        );
    }

    @Test
    void removesDiacritics() {
        assertEquals(
                "algoros",
                normalizer.normalize("Algorós")
        );
    }

    @Test
    void normalizesAlternativeNames() {
        assertEquals(
                "l altet",
                normalizer.normalize("L'Altet")
        );
    }

    @Test
    void normalizesMultipleSpaces() {
        assertEquals(
                "el altet",
                normalizer.normalize("  El    Altet  ")
        );
    }

    @Test
    void normalizesCompoundNames() {
        assertEquals(
                "elx elche",
                normalizer.normalize("Elx/Elche")
        );
    }

    @Test
    void preservesPostalCodeLeadingZero() {
        assertEquals(
                "03195",
                normalizer.normalize("03195")
        );
    }

    @Test
    void removesUnsupportedCharacters() {
        assertEquals(
                "",
                normalizer.normalize("!!!")
        );
    }
}