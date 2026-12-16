package com.sportmate.backend.auth.infrastructure.security.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Independent RFC 6238 Appendix B vectors reduced to six digits. */
class TotpServiceTest {

    private static final byte[] SECRET = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
    private static final long FIRST_TIMESTAMP = 59L;
    private static final long SECOND_TIMESTAMP = 1_111_111_109L;
    private static final long FIRST_STEP = 1L;
    private static final long PREVIOUS_STEP = 0L;
    private static final String FIRST_CODE = "287082";
    private static final String SECOND_CODE = "081804";
    private static final String INVALID_CODE = "ABCDEF";
    private static final String BASE32_SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";
    private static final String EXPECTED_URI = "otpauth://totp/SportMate:test%40example.test?secret="
            + BASE32_SECRET + "&issuer=SportMate&algorithm=SHA1&digits=6&period=30";
    private static final String EMAIL = "test@example.test";
    private final TotpService service = new TotpService();

    @Test
    void matchesFirstRfcVector() {
        assertEquals(OptionalLong.of(FIRST_STEP), service.verify(SECRET, FIRST_CODE,
                Instant.ofEpochSecond(FIRST_TIMESTAMP), null));
    }

    @Test
    void matchesLeadingZeroRfcVector() {
        assertTrue(service.verify(SECRET, SECOND_CODE,
                Instant.ofEpochSecond(SECOND_TIMESTAMP), null).isPresent());
    }

    @Test
    void rejectsPreviouslyAcceptedStep() {
        assertFalse(service.verify(SECRET, FIRST_CODE,
                Instant.ofEpochSecond(FIRST_TIMESTAMP), FIRST_STEP).isPresent());
    }

    @Test
    void permitsNewerStepOnly() {
        assertTrue(service.verify(SECRET, FIRST_CODE,
                Instant.ofEpochSecond(FIRST_TIMESTAMP), PREVIOUS_STEP).isPresent());
    }

    @Test
    void rejectsMalformedCode() {
        assertFalse(service.verify(SECRET, INVALID_CODE,
                Instant.ofEpochSecond(FIRST_TIMESTAMP), null).isPresent());
    }

    @Test
    void createsCompatibleAuthenticatorUri() {
        assertEquals(EXPECTED_URI, new TotpEnrollmentService().createUri(EMAIL, SECRET));
    }
}
