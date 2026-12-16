package com.sportmate.backend.operator.application.constant;

public final class OperatorConstant {

    public static final String PROFILE = "operator";
    public static final String NON_OPERATOR_PROFILE = "!operator";
    public static final String RUN_PROFILE = "operator & !test";
    public static final String ACTOR = "LOCAL_OPERATOR";
    public static final String GLOBAL_TARGET = "GLOBAL";
    public static final int PAGE_SIZE = 50;
    public static final int FIRST_PAGE = 0;
    public static final int MAX_PAGE = 10000;
    public static final int SUCCESS_EXIT = 0;
    public static final String ACCOUNT_NOT_FOUND = "Account not found";
    public static final String ACCOUNT_DISABLED = "Account already disabled";
    public static final String INVALID_PAGE = "Invalid page";
    public static final String NO_TERMINAL = "A private interactive terminal is required";
    public static final String WEB_FORBIDDEN = "Operator mode cannot run with an HTTP server";
    public static final String MISSING_RESULT = "Operator query did not return a result";
    public static final String AUDIT_FAILURE = "Administrative operation failed; audit storage unavailable";

    private OperatorConstant() {
        // no-op
    }
}
