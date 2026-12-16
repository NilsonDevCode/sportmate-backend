package com.sportmate.backend.auth.integration;

import com.sportmate.backend.geography.constant.GeographyFixtureConstant;

/** Defines independent API expectations and synthetic credentials for integration tests. */
final class AuthFixtureConstant {

    static final String AUTH_PATH = "/api/v1/auth";
    static final String REGISTER_PATH = AUTH_PATH + "/register";
    static final String LOGIN_PATH = AUTH_PATH + "/login";
    static final String REFRESH_PATH = AUTH_PATH + "/refresh";
    static final String LOGOUT_PATH = AUTH_PATH + "/logout";
    static final String LOGOUT_ALL_PATH = AUTH_PATH + "/logout-all";
    static final String PROFILE_PATH = "/api/v1/users/me";
    static final String CHANGE_PASSWORD_PATH = PROFILE_PATH + "/change-password";
    static final String DELETION_PATH = PROFILE_PATH + "/deletion";

    static final String EMAIL = "citizen@example.test";
    static final String UPPERCASE_EMAIL = "CITIZEN@EXAMPLE.TEST";
    static final String OTHER_EMAIL = "other@example.test";
    static final String UNKNOWN_EMAIL = "unknown@example.test";
    static final String PASSWORD = "DemoPass123!";
    static final String WRONG_PASSWORD = "WrongPass123!";
    static final String NEW_PASSWORD = "NewDemoPass456!";
    static final String MINIMUM_PASSWORD = "Demo123!";
    static final String SHORT_PASSWORD = "Demo123";
    static final String FIRST_NAME = "Carlos";
    static final String LAST_NAME = "Garcia";
    static final String UPDATED_FIRST_NAME = "Carlos Alberto";
    static final String CITIZEN_ROLE = "CITIZEN";
    static final long ELCHE_ID = GeographyFixtureConstant.ELCHE_ID;
    static final long ELCHE_ALTET_ID = GeographyFixtureConstant.EL_ALTET_ID;
    static final long ALICANTE_ID = GeographyFixtureConstant.ALICANTE_ID;
    static final long BALSARES_ID = 3_065_000_402L;
    static final String POSTAL_CODE = GeographyFixtureConstant.EL_ALTET_POSTAL_CODE;
    static final String INVALID_POSTAL_CODE = "99999";

    static final String REGISTER_BODY = """
            {"email":"%s","password":"%s","passwordConfirmation":"%s",
             "firstName":"%s","lastName":"%s","municipalityId":%d,
             "localityId":%d,"postalCode":"%s"}
            """;
    static final String REGISTER_WITHOUT_CONFIRMATION_BODY = """
            {"email":"%s","password":"%s","firstName":"%s","lastName":"%s",
             "municipalityId":%d,"localityId":%d,"postalCode":"%s"}
            """.formatted(EMAIL, PASSWORD, FIRST_NAME, LAST_NAME, ELCHE_ID, ELCHE_ALTET_ID, POSTAL_CODE);
    static final String LOGIN_BODY = """
            {"email":"%s","password":"%s"}
            """;
    static final String REFRESH_BODY = """
            {"refreshToken":"%s"}
            """;
    static final String CHANGE_PASSWORD_BODY = """
            {"currentPassword":"%s","newPassword":"%s","newPasswordConfirmation":"%s"}
            """;
    static final String CHANGE_WITHOUT_CONFIRMATION_BODY = """
            {"currentPassword":"%s","newPassword":"%s"}
            """.formatted(PASSWORD, NEW_PASSWORD);
    static final String DELETION_BODY = """
            {"currentPassword":"%s"}
            """;
    static final String UPDATE_NAME_BODY = """
            {"firstName":"%s"}
            """.formatted(UPDATED_FIRST_NAME);
    static final String UPDATE_RESIDENCE_BODY = """
            {"residence":{"municipalityId":%d,"localityId":%d,"postalCode":"%s"}}
            """.formatted(ELCHE_ID, BALSARES_ID, POSTAL_CODE);
    static final String INVALID_RESIDENCE_BODY = """
            {"residence":{"municipalityId":%d,"localityId":%d}}
            """.formatted(ALICANTE_ID, ELCHE_ALTET_ID);
    static final String EMPTY_BODY = "{}";
    static final String BEARER_PREFIX = "Bearer ";
    static final String BEARER_TYPE = "Bearer";
    static final String NO_STORE = "no-store";
    static final String ACCESS_TOKEN_JSON = "$.accessToken";
    static final String REFRESH_TOKEN_JSON = "$.refreshToken";
    static final String TOKEN_TYPE_JSON = "$.tokenType";
    static final String ACCESS_EXPIRATION_JSON = "$.accessTokenExpiresAt";
    static final String REFRESH_EXPIRATION_JSON = "$.refreshTokenExpiresAt";
    static final String ID_JSON = "$.id";
    static final String EMAIL_JSON = "$.email";
    static final String ROLE_JSON = "$.role";
    static final String FIRST_NAME_JSON = "$.firstName";
    static final String LAST_NAME_JSON = "$.lastName";
    static final String MUNICIPALITY_JSON = "$.municipalityId";
    static final String LOCALITY_JSON = "$.localityId";
    static final String POSTAL_CODE_JSON = "$.postalCode";
    static final String PASSWORD_HASH_JSON = "$.passwordHash";
    static final String PASSWORD_JSON = "$.password";
    static final String ERROR_CODE_JSON = "$.code";
    static final String ERROR_MESSAGE_JSON = "$.message";
    static final String INVALID_CREDENTIALS_MESSAGE = "Invalid email or password";
    static final String TOO_MANY_REQUESTS_CODE = "TOO_MANY_REQUESTS";
    static final String UNAUTHORIZED_CODE = "UNAUTHORIZED";
    static final String CONFIRMATION_MESSAGE = "Password confirmation does not match";
    static final String WRONG_ISSUER = "https://invalid.example.test";
    static final String WRONG_AUDIENCE = "other-api";
    static final int EMPTY_COUNT = 0;
    static final int SINGLE_COUNT = 1;
    static final int FAILED_BEFORE_LOCK = 3;
    static final int IP_LIMIT = 60;
    static final int CONCURRENT_ATTEMPTS = 6;
    static final int EXPECTED_CONCURRENT_UNAUTHORIZED = 3;
    static final int EXPECTED_CONCURRENT_LOCKED = 3;
    static final int EXPECTED_REFRESH_LENGTH = 43;
    static final int HASH_LENGTH = 64;
    static final int TIMEOUT_SECONDS = 60;
    static final int EXPIRED_ACCESS_MINUTES = 16;
    static final long LOCK_SECONDS = 300L;
    static final long ACCESS_SECONDS = 900L;
    static final long SESSION_SECONDS = 2_592_000L;

    static final String DELETE_ATTEMPTS_SQL = "DELETE FROM credential_attempts";
    static final String DELETE_EVENTS_SQL = "DELETE FROM events";
    static final String DELETE_USERS_SQL = "DELETE FROM users";
    static final String DELETE_TOWN_HALLS_SQL = "DELETE FROM town_halls";
    static final String DATABASE_NAME_SQL = "SELECT current_database()";
    static final String TEST_DATABASE_NAME = "sportmate_test";
    static final String USER_HASH_SQL = "SELECT password_hash FROM users WHERE email = ?";
    static final String USER_COUNT_SQL = "SELECT COUNT(*) FROM users WHERE email = ?";
    static final String SESSION_COUNT_SQL = "SELECT COUNT(*) FROM refresh_tokens WHERE user_id = ?";
    static final String TOKEN_HASH_SQL = "SELECT token_hash FROM refresh_tokens WHERE user_id = ?";
    static final String EXPIRE_ACCOUNT_WINDOWS_SQL = """
            UPDATE credential_attempts SET expires_at = CURRENT_TIMESTAMP - INTERVAL '1 second'
            WHERE attempt_key LIKE 'account:%'
            """;
    static final String EXPIRE_IP_WINDOWS_SQL = """
            UPDATE credential_attempts SET expires_at = CURRENT_TIMESTAMP - INTERVAL '1 second'
            WHERE attempt_key LIKE 'ip:%'
            """;
    static final String EXPIRE_SESSION_SQL = """
            UPDATE refresh_tokens SET created_at = CURRENT_TIMESTAMP - INTERVAL '31 days',
                expires_at = CURRENT_TIMESTAMP - INTERVAL '1 day' WHERE user_id = ?
            """;
    static final String DISABLE_USER_SQL = "UPDATE users SET enabled = false WHERE email = ?";
    static final String MUNICIPAL_ROLE_SQL = """
            UPDATE users SET role = 'MUNICIPAL_ADMIN',
                municipal_access_state = 'PASSWORD_CHANGE_REQUIRED' WHERE email = ?
            """;

    private AuthFixtureConstant() {
        // no-op
    }
}
