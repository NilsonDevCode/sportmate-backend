package com.sportmate.backend.auth.application.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies password policy boundaries independently of persistence and Spring. */
class PasswordPolicyTest {

    private static final String VALID_PASSWORD = "Demo123!";
    private static final String SHORT_PASSWORD = "Demo123";
    private static final String OTHER_PASSWORD = "Other123!";
    private static final String ASCII_CHARACTER = "a";
    private static final String MULTIBYTE_CHARACTER = "\u00e9";
    private static final String INVALID_NULL_CHARACTER = "Demo123!\0";
    private static final String BLANK_PASSWORD = "        ";
    private static final int MAX_BYTES = 72;
    private static final int EXCESSIVE_BYTES = 73;
    private static final int MULTIBYTE_OVER_LIMIT_COUNT = 37;

    private final PasswordPolicy policy = new PasswordPolicy();

    @Test
    void acceptsEightCharactersWithMatchingConfirmation() {
        assertDoesNotThrow(() -> policy.validateNewPassword(VALID_PASSWORD, VALID_PASSWORD));
    }

    @Test
    void rejectsSevenCharacters() {
        assertBadRequest(SHORT_PASSWORD, SHORT_PASSWORD);
    }

    @Test
    void rejectsDifferentConfirmation() {
        assertBadRequest(VALID_PASSWORD, OTHER_PASSWORD);
    }

    @Test
    void rejectsMissingConfirmation() {
        assertBadRequest(VALID_PASSWORD, null);
    }

    @Test
    void enforcesBcryptByteBoundary() {
        assertTrue(policy.isSupported(ASCII_CHARACTER.repeat(MAX_BYTES)));
        assertFalse(policy.isSupported(ASCII_CHARACTER.repeat(EXCESSIVE_BYTES)));
    }

    @Test
    void rejectsUnicodePasswordExceedingUtf8ByteLimit() {
        assertFalse(policy.isSupported(MULTIBYTE_CHARACTER.repeat(MULTIBYTE_OVER_LIMIT_COUNT)));
    }

    @Test
    void rejectsNullCharactersAndBlankPasswords() {
        assertFalse(policy.isSupported(INVALID_NULL_CHARACTER));
        assertFalse(policy.isSupported(BLANK_PASSWORD));
        assertFalse(policy.isSupported(null));
    }

    private void assertBadRequest(String password, String confirmation) {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> policy.validateNewPassword(password, confirmation));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
