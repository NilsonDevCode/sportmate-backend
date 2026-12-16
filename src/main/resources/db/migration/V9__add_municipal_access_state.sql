ALTER TABLE users
    ADD COLUMN municipal_access_state VARCHAR(32);

UPDATE users
SET municipal_access_state = 'PASSWORD_CHANGE_REQUIRED'
WHERE role = 'MUNICIPAL_ADMIN';

ALTER TABLE users
    ADD CONSTRAINT ck_users_municipal_access_state
    CHECK (
        (role = 'CITIZEN' AND municipal_access_state IS NULL)
        OR (
            role = 'MUNICIPAL_ADMIN'
            AND municipal_access_state IS NOT NULL
            AND municipal_access_state IN (
                'PASSWORD_CHANGE_REQUIRED',
                'MFA_ENROLLMENT_REQUIRED',
                'READY'
            )
        )
    );
