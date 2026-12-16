package com.sportmate.backend.auth.application.exception;

import com.sportmate.backend.auth.application.constant.LoginAttemptConstant;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Reports rejected credentials or a temporary attempt restriction. */
public class CredentialAttemptException extends ResponseStatusException {

    private static final long serialVersionUID = 1L;

    private final HttpHeaders headers;

    public CredentialAttemptException(HttpStatus status, String message) {
        super(status, message);
        this.headers = new HttpHeaders();
    }

    public CredentialAttemptException(Duration remaining) {
        this(HttpStatus.TOO_MANY_REQUESTS, LoginAttemptConstant.LOCKED_MESSAGE);
        long seconds = Math.max(
                LoginAttemptConstant.MIN_RETRY_SECONDS,
                remaining.toSeconds() + (remaining.getNano() == LoginAttemptConstant.EMPTY_ATTEMPT_COUNT
                        ? LoginAttemptConstant.EMPTY_ATTEMPT_COUNT
                        : LoginAttemptConstant.ATTEMPT_INCREMENT)
        );
        headers.set(HttpHeaders.RETRY_AFTER, Long.toString(seconds));
    }

    @Override
    public HttpHeaders getHeaders() {
        return headers;
    }
}
