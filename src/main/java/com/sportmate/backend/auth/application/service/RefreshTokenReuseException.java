package com.sportmate.backend.auth.application.service;

import com.sportmate.backend.auth.application.constant.AuthTokenConstant;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Signals token reuse after the affected session has been revoked. */
final class RefreshTokenReuseException extends ResponseStatusException {

    private static final long serialVersionUID = 1L;

    RefreshTokenReuseException() {
        super(HttpStatus.UNAUTHORIZED, AuthTokenConstant.INVALID_REFRESH_TOKEN_MESSAGE);
    }
}
