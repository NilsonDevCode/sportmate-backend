package com.sportmate.backend.auth.application.service;

import com.sportmate.backend.auth.application.constant.AuthCredentialConstant;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Enforces password security requirements before BCrypt processing.
 */
@Component
public class PasswordPolicy {

    private static final int FIRST_CHARACTER_INDEX = 0;

    private static final String NULL_CHARACTER = "\0";

    public void validateNewPassword(String password) {
        if (!isSupported(password)
                || !hasMinimumLength(password)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    AuthCredentialConstant.INVALID_PASSWORD_MESSAGE
            );
        }
    }

    public void validateNewPassword(
            String password,
            String passwordConfirmation
    ) {
        validateNewPassword(password);

        if (!password.equals(passwordConfirmation)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    AuthCredentialConstant.PASSWORD_CONFIRMATION_MISMATCH_MESSAGE
            );
        }
    }

    public boolean isSupported(String password) {
        return password != null
                && !password.isBlank()
                && !password.contains(NULL_CHARACTER)
                && StandardCharsets.UTF_8.newEncoder().canEncode(password)
                && hasValidByteLength(password);
    }

    private boolean hasMinimumLength(String password) {
        int characterCount = password.codePointCount(
                FIRST_CHARACTER_INDEX,
                password.length()
        );

        return characterCount
                >= AuthCredentialConstant.MIN_PASSWORD_LENGTH;
    }

    private boolean hasValidByteLength(String password) {
        int byteLength = password
                .getBytes(StandardCharsets.UTF_8)
                .length;

        return byteLength
                <= AuthCredentialConstant.MAX_PASSWORD_BYTES;
    }
}
