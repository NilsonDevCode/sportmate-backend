package com.sportmate.backend.shared.presentation.constant;

/** Defines safe error messages used in API responses. */
public final class ApiErrorConstant {

    public static final String UNKNOWN_STATUS_CODE = "HTTP_ERROR";
    public static final String VALIDATION_MESSAGE = "Request validation failed";
    public static final String INVALID_BODY_MESSAGE = "Invalid or missing request body";
    public static final String UNAUTHORIZED_MESSAGE = "Authentication required or invalid credentials";
    public static final String FORBIDDEN_MESSAGE = "Access denied";
    public static final String INTERNAL_ERROR_MESSAGE = "An internal server error occurred";
    public static final String DEFAULT_ERROR_MESSAGE = "Request could not be processed";
    public static final String UNEXPECTED_ERROR_LOG = "Unexpected API error: {}";

    private ApiErrorConstant() {
        // no-op
    }
}
