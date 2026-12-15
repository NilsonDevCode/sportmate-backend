package com.sportmate.backend.geography.application.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Normalizes geographical search input.
 */
@Component
public class GeographySearchNormalizer {

    private static final Pattern DIACRITICS_PATTERN =
            Pattern.compile("\\p{M}+");

    private static final Pattern NON_ALPHANUMERIC_PATTERN =
            Pattern.compile("[^a-z0-9]+");

    private static final String EMPTY_TEXT = "";
    private static final String SPACE = " ";

    public String normalize(String query) {
        String lowercase = query.toLowerCase(Locale.ROOT);

        String decomposed = Normalizer.normalize(
                lowercase,
                Normalizer.Form.NFKD
        );

        String withoutDiacritics = DIACRITICS_PATTERN
                .matcher(decomposed)
                .replaceAll(EMPTY_TEXT);

        return NON_ALPHANUMERIC_PATTERN
                .matcher(withoutDiacritics)
                .replaceAll(SPACE)
                .strip();
    }
}