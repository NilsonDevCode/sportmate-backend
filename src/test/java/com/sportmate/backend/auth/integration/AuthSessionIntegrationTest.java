package com.sportmate.backend.auth.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifies the complete citizen authentication contract with real PostgreSQL and RSA. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class AuthSessionIntegrationTest extends AuthIntegrationSupport {

    private static final String SHA_256 = "SHA-256";
    private static final String BAD_SIGNATURE_REPLACEMENT = "A";
    private static final String ALTERNATIVE_SIGNATURE_REPLACEMENT = "B";
    private static final char JWT_SEPARATOR = '.';
    private static final int SIGNATURE_OFFSET = 1;
    private static final String ISSUER = "sportmate-backend";
    private static final String AUDIENCE = "sportmate-api";

    private final PasswordEncoder passwordEncoder;
    private final JwtDecoder jwtDecoder;
    private final JwtEncoder jwtEncoder;

    @Autowired
    AuthSessionIntegrationTest(WebApplicationContext context, JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder, JwtDecoder jwtDecoder, JwtEncoder jwtEncoder) {
        super(context, jdbcTemplate);
        this.passwordEncoder = passwordEncoder;
        this.jwtDecoder = jwtDecoder;
        this.jwtEncoder = jwtEncoder;
    }

    @Test
    void registersCitizenWithRealTokensAndHashOnlyStorage() throws Exception {
        MvcResult result = postJson(AuthFixtureConstant.REGISTER_PATH,
                registrationBody(AuthFixtureConstant.UPPERCASE_EMAIL))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, AuthFixtureConstant.NO_STORE))
                .andExpect(jsonPath(AuthFixtureConstant.TOKEN_TYPE_JSON).value(AuthFixtureConstant.BEARER_TYPE))
                .andReturn();
        Session session = session(result);
        assertTokenContract(session);
        assertStoredCredentials(session);
    }

    @Test
    void permitsExactlyEightPasswordCharacters() throws Exception {
        postJson(AuthFixtureConstant.REGISTER_PATH, registrationBody(AuthFixtureConstant.EMAIL,
                AuthFixtureConstant.MINIMUM_PASSWORD, AuthFixtureConstant.MINIMUM_PASSWORD,
                AuthFixtureConstant.ELCHE_ID, AuthFixtureConstant.ELCHE_ALTET_ID,
                AuthFixtureConstant.POSTAL_CODE)).andExpect(status().isCreated());
    }

    @Test
    void rejectsShortPassword() throws Exception {
        postJson(AuthFixtureConstant.REGISTER_PATH, registrationBody(AuthFixtureConstant.EMAIL,
                AuthFixtureConstant.SHORT_PASSWORD, AuthFixtureConstant.SHORT_PASSWORD,
                AuthFixtureConstant.ELCHE_ID, AuthFixtureConstant.ELCHE_ALTET_ID,
                AuthFixtureConstant.POSTAL_CODE)).andExpect(status().isBadRequest());
        assertNoAccountCreated();
    }

    @Test
    void rejectsMismatchedRegistrationPassword() throws Exception {
        postJson(AuthFixtureConstant.REGISTER_PATH, registrationBody(AuthFixtureConstant.EMAIL,
                AuthFixtureConstant.PASSWORD, AuthFixtureConstant.WRONG_PASSWORD,
                AuthFixtureConstant.ELCHE_ID, AuthFixtureConstant.ELCHE_ALTET_ID,
                AuthFixtureConstant.POSTAL_CODE)).andExpect(status().isBadRequest())
                .andExpect(jsonPath(AuthFixtureConstant.ERROR_MESSAGE_JSON)
                        .value(AuthFixtureConstant.CONFIRMATION_MESSAGE));
        assertNoAccountCreated();
    }

    @Test
    void requiresPasswordConfirmationDuringRegistration() throws Exception {
        postJson(AuthFixtureConstant.REGISTER_PATH, AuthFixtureConstant.REGISTER_WITHOUT_CONFIRMATION_BODY)
                .andExpect(status().isBadRequest());
        assertNoAccountCreated();
    }

    @Test
    void rejectsDuplicateNormalizedEmail() throws Exception {
        register(AuthFixtureConstant.EMAIL);
        postJson(AuthFixtureConstant.REGISTER_PATH, registrationBody(AuthFixtureConstant.UPPERCASE_EMAIL))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsLocalityOutsideMunicipality() throws Exception {
        postJson(AuthFixtureConstant.REGISTER_PATH, registrationBody(AuthFixtureConstant.EMAIL,
                AuthFixtureConstant.PASSWORD, AuthFixtureConstant.PASSWORD, AuthFixtureConstant.ALICANTE_ID,
                AuthFixtureConstant.ELCHE_ALTET_ID, AuthFixtureConstant.POSTAL_CODE))
                .andExpect(status().isBadRequest());
        assertNoAccountCreated();
    }

    @Test
    void rejectsPostalCodeOutsideResidence() throws Exception {
        postJson(AuthFixtureConstant.REGISTER_PATH, registrationBody(AuthFixtureConstant.EMAIL,
                AuthFixtureConstant.PASSWORD, AuthFixtureConstant.PASSWORD, AuthFixtureConstant.ELCHE_ID,
                AuthFixtureConstant.ELCHE_ALTET_ID, AuthFixtureConstant.INVALID_POSTAL_CODE))
                .andExpect(status().isBadRequest());
        assertNoAccountCreated();
    }

    @Test
    void authenticatesWithNormalizedEmail() throws Exception {
        register(AuthFixtureConstant.EMAIL);
        Session second = session(login(AuthFixtureConstant.UPPERCASE_EMAIL, AuthFixtureConstant.PASSWORD)
                .andExpect(status().isOk()).andReturn());
        profile(second.accessToken()).andExpect(status().isOk());
    }

    @Test
    void rejectsUnknownEmailAndWrongPasswordWithSameMessage() throws Exception {
        register(AuthFixtureConstant.EMAIL);
        assertInvalidCredentials(AuthFixtureConstant.EMAIL, AuthFixtureConstant.WRONG_PASSWORD);
        assertInvalidCredentials(AuthFixtureConstant.UNKNOWN_EMAIL, AuthFixtureConstant.WRONG_PASSWORD);
    }

    @Test
    void requiresAccessTokenForProfile() throws Exception {
        mockMvc.perform(get(AuthFixtureConstant.PROFILE_PATH)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath(AuthFixtureConstant.ERROR_CODE_JSON).value(AuthFixtureConstant.UNAUTHORIZED_CODE));
    }

    @Test
    void rejectsModifiedSignature() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        profile(tamperSignature(session.accessToken())).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsExpiredSignedAccessToken() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        Instant expiration = Instant.now().minus(Duration.ofMinutes(AuthFixtureConstant.EXPIRED_ACCESS_MINUTES));
        JwtClaimsSet claims = copyClaims(session).issuedAt(expiration.minusSeconds(AuthFixtureConstant.ACCESS_SECONDS))
                .expiresAt(expiration).build();
        profile(sign(claims)).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsSignedTokenWithWrongIssuer() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        profile(sign(copyClaims(session).issuer(AuthFixtureConstant.WRONG_ISSUER).build()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsSignedTokenWithWrongAudience() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        profile(sign(copyClaims(session).audience(List.of(AuthFixtureConstant.WRONG_AUDIENCE)).build()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rotatesRefreshTokenWithoutExtendingSession() throws Exception {
        Session original = register(AuthFixtureConstant.EMAIL);
        Session rotated = session(refresh(original.refreshToken()).andExpect(status().isOk()).andReturn());
        assertNotEquals(original.refreshToken(), rotated.refreshToken());
        assertNotEquals(original.accessToken(), rotated.accessToken());
        assertEquals(original.refreshExpiration(), rotated.refreshExpiration());
        profile(rotated.accessToken()).andExpect(status().isOk());
    }

    @Test
    void reusedRefreshTokenRevokesEntireSessionButNotOtherDevices() throws Exception {
        Session original = register(AuthFixtureConstant.EMAIL);
        Session independent = session(login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD)
                .andExpect(status().isOk()).andReturn());
        Session rotated = session(refresh(original.refreshToken()).andExpect(status().isOk()).andReturn());
        refresh(original.refreshToken()).andExpect(status().isUnauthorized());
        profile(rotated.accessToken()).andExpect(status().isUnauthorized());
        refresh(rotated.refreshToken()).andExpect(status().isUnauthorized());
        profile(independent.accessToken()).andExpect(status().isOk());
    }

    @Test
    void rejectsExpiredRefreshSession() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        jdbcTemplate.update(AuthFixtureConstant.EXPIRE_SESSION_SQL, userId(session));
        refresh(session.refreshToken()).andExpect(status().isUnauthorized());
        profile(session.accessToken()).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesOnlySelectedSession() throws Exception {
        Session first = register(AuthFixtureConstant.EMAIL);
        Session second = session(login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD)
                .andExpect(status().isOk()).andReturn());
        logout(first.refreshToken()).andExpect(status().isNoContent());
        profile(first.accessToken()).andExpect(status().isUnauthorized());
        refresh(first.refreshToken()).andExpect(status().isUnauthorized());
        profile(second.accessToken()).andExpect(status().isOk());
    }

    @Test
    void logoutAllRevokesEverySession() throws Exception {
        Session first = register(AuthFixtureConstant.EMAIL);
        Session second = session(login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD)
                .andExpect(status().isOk()).andReturn());
        postAuthenticated(AuthFixtureConstant.LOGOUT_ALL_PATH, second.accessToken(), AuthFixtureConstant.EMPTY_BODY)
                .andExpect(status().isNoContent());
        profile(first.accessToken()).andExpect(status().isUnauthorized());
        profile(second.accessToken()).andExpect(status().isUnauthorized());
        refresh(second.refreshToken()).andExpect(status().isUnauthorized());
    }

    @Test
    void disablingAccountInvalidatesSessionsAndLogin() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        jdbcTemplate.update(AuthFixtureConstant.DISABLE_USER_SQL, AuthFixtureConstant.EMAIL);
        profile(session.accessToken()).andExpect(status().isUnauthorized());
        refresh(session.refreshToken()).andExpect(status().isUnauthorized());
        assertInvalidCredentials(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD);
    }

    @Test
    void municipalAccountCannotBypassPendingMfaImplementation() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        jdbcTemplate.update(AuthFixtureConstant.MUNICIPAL_ROLE_SQL, AuthFixtureConstant.EMAIL);
        login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD).andExpect(status().isForbidden());
        profile(session.accessToken()).andExpect(status().isUnauthorized());
        refresh(session.refreshToken()).andExpect(status().isForbidden());
    }

    private void assertTokenContract(Session session) {
        Jwt token = jwtDecoder.decode(session.accessToken());
        assertEquals(ISSUER, token.getClaimAsString(JwtClaimNames.ISS));
        assertTrue(token.getAudience().contains(AUDIENCE));
        assertEquals(AuthFixtureConstant.ACCESS_SECONDS,
                Duration.between(token.getIssuedAt(), token.getExpiresAt()).toSeconds());
        assertEquals(AuthFixtureConstant.SESSION_SECONDS,
                Duration.between(token.getIssuedAt(), Instant.parse(session.refreshExpiration())).toSeconds());
        assertEquals(token.getExpiresAt(), Instant.parse(session.accessExpiration()));
        assertEquals(AuthFixtureConstant.EXPECTED_REFRESH_LENGTH, session.refreshToken().length());
    }

    private void assertStoredCredentials(Session session) throws Exception {
        UUID id = userId(session);
        String passwordHash = jdbcTemplate.queryForObject(AuthFixtureConstant.USER_HASH_SQL,
                String.class, AuthFixtureConstant.EMAIL);
        String refreshHash = jdbcTemplate.queryForObject(AuthFixtureConstant.TOKEN_HASH_SQL, String.class, id);
        assertNotEquals(AuthFixtureConstant.PASSWORD, passwordHash);
        assertTrue(passwordEncoder.matches(AuthFixtureConstant.PASSWORD, passwordHash));
        assertEquals(AuthFixtureConstant.HASH_LENGTH, refreshHash.length());
        assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance(SHA_256)
                .digest(session.refreshToken().getBytes(StandardCharsets.UTF_8))), refreshHash);
        assertFalse(refreshHash.equals(session.refreshToken()));
    }

    private void assertNoAccountCreated() {
        assertEquals(AuthFixtureConstant.EMPTY_COUNT, jdbcTemplate.queryForObject(
                AuthFixtureConstant.USER_COUNT_SQL, Integer.class, AuthFixtureConstant.EMAIL));
    }

    private void assertInvalidCredentials(String email, String password) throws Exception {
        login(email, password).andExpect(status().isUnauthorized())
                .andExpect(jsonPath(AuthFixtureConstant.ERROR_MESSAGE_JSON)
                        .value(AuthFixtureConstant.INVALID_CREDENTIALS_MESSAGE));
    }

    private String tamperSignature(String token) {
        int index = token.lastIndexOf(JWT_SEPARATOR) + SIGNATURE_OFFSET;
        String replacement = token.startsWith(BAD_SIGNATURE_REPLACEMENT, index)
                ? ALTERNATIVE_SIGNATURE_REPLACEMENT : BAD_SIGNATURE_REPLACEMENT;
        return token.substring(AuthFixtureConstant.EMPTY_COUNT, index) + replacement
                + token.substring(index + SIGNATURE_OFFSET);
    }

    private JwtClaimsSet.Builder copyClaims(Session session) {
        Jwt token = jwtDecoder.decode(session.accessToken());
        return JwtClaimsSet.builder().claims(claims -> claims.putAll(token.getClaims()))
                .issuer(ISSUER);
    }

    private String sign(JwtClaimsSet claims) {
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(SignatureAlgorithm.RS256).build(), claims)).getTokenValue();
    }
}
