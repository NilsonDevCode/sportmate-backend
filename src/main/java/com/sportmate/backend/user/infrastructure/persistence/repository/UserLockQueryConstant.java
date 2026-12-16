package com.sportmate.backend.user.infrastructure.persistence.repository;

final class UserLockQueryConstant {

    static final String ID_PARAMETER = "id";
    static final String EMAIL_PARAMETER = "email";
    static final boolean NATIVE_QUERY = true;
    static final String LOCK_BY_ID = "SELECT * FROM users WHERE id = :" + ID_PARAMETER + " FOR NO KEY UPDATE";
    static final String LOCK_BY_EMAIL = "SELECT * FROM users WHERE email = :" + EMAIL_PARAMETER + " FOR NO KEY UPDATE";

    private UserLockQueryConstant() {
        // no-op
    }
}
