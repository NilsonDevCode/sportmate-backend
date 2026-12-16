package com.sportmate.backend.geography.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import com.sportmate.backend.geography.constant.GeographyFixtureConstant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies geographical catalogue migrations and database integrity.
 */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class GeographyCatalogueIntegrationTest {

    private static final long EXPECTED_PROVINCES = 52L;
    private static final long EXPECTED_MUNICIPALITIES = 8_132L;
    private static final long EXPECTED_LOCALITIES = 72_126L;
    private static final long EXPECTED_POSTAL_ASSOCIATIONS = 19_967L;
    private static final long EXPECTED_DISTINCT_POSTAL_CODES = 10_412L;
    private static final long EXPECTED_INVALID_RECORDS = 0L;

    private static final String INVALID_POSTAL_CODE = "3195";

    private static final String COUNT_COUNTRIES_QUERY = "SELECT COUNT(*) FROM countries";
    private static final String COUNT_COMMUNITIES_QUERY = "SELECT COUNT(*) FROM autonomous_communities";
    private static final String COUNT_PROVINCES_QUERY = "SELECT COUNT(*) FROM provinces";
    private static final String COUNT_MUNICIPALITIES_QUERY = "SELECT COUNT(*) FROM municipalities";
    private static final String COUNT_LOCALITIES_QUERY = "SELECT COUNT(*) FROM localities";
    private static final String COUNT_POSTAL_ASSOCIATIONS_QUERY =
            "SELECT COUNT(*) FROM locality_postal_codes";
    private static final String COUNT_DISTINCT_POSTAL_CODES_QUERY = """
            SELECT COUNT(DISTINCT postal_code)
            FROM locality_postal_codes
            """;
    private static final String COUNT_INVALID_MUNICIPALITY_RELATIONSHIPS_QUERY = """
            SELECT COUNT(*)
            FROM localities l
            LEFT JOIN municipalities m
                ON m.id = l.municipality_id
            WHERE m.id IS NULL
            """;
    private static final String COUNT_INVALID_POSTAL_RELATIONSHIPS_QUERY = """
            SELECT COUNT(*)
            FROM locality_postal_codes pc
            LEFT JOIN localities l
                ON l.id = pc.locality_id
                AND l.municipality_id = pc.municipality_id
            WHERE pc.locality_id IS NOT NULL
                AND l.id IS NULL
            """;
    private static final String COUNT_SHARED_POSTAL_CODES_QUERY = """
            SELECT COUNT(*)
            FROM locality_postal_codes
            WHERE municipality_id = ?
                AND postal_code = ?
                AND locality_id IS NOT NULL
            """;
    private static final String INSERT_POSTAL_ASSOCIATION_QUERY = """
            INSERT INTO locality_postal_codes (
                municipality_id,
                locality_id,
                postal_code
            )
            VALUES (?, ?, ?)
            """;

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    GeographyCatalogueIntegrationTest(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    void importsCountries() {
        assertEquals(
                (long) GeographyFixtureConstant.EXPECTED_COUNTRIES,
                countRows(COUNT_COUNTRIES_QUERY)
        );
    }

    @Test
    void importsAutonomousCommunities() {
        assertEquals(
                (long) GeographyFixtureConstant.EXPECTED_COMMUNITIES,
                countRows(COUNT_COMMUNITIES_QUERY)
        );
    }

    @Test
    void importsProvinces() {
        assertEquals(
                EXPECTED_PROVINCES,
                countRows(COUNT_PROVINCES_QUERY)
        );
    }

    @Test
    void importsMunicipalities() {
        assertEquals(
                EXPECTED_MUNICIPALITIES,
                countRows(COUNT_MUNICIPALITIES_QUERY)
        );
    }

    @Test
    void importsLocalities() {
        assertEquals(
                EXPECTED_LOCALITIES,
                countRows(COUNT_LOCALITIES_QUERY)
        );
    }

    @Test
    void importsPostalAssociations() {
        assertEquals(
                EXPECTED_POSTAL_ASSOCIATIONS,
                countRows(COUNT_POSTAL_ASSOCIATIONS_QUERY)
        );
    }

    @Test
    void importsDistinctPostalCodes() {
        assertEquals(
                EXPECTED_DISTINCT_POSTAL_CODES,
                countRows(COUNT_DISTINCT_POSTAL_CODES_QUERY)
        );
    }

    @Test
    void preservesValidMunicipalityRelationships() {
        assertEquals(
                EXPECTED_INVALID_RECORDS,
                countRows(COUNT_INVALID_MUNICIPALITY_RELATIONSHIPS_QUERY)
        );
    }

    @Test
    void preservesValidPostalRelationships() {
        assertEquals(
                EXPECTED_INVALID_RECORDS,
                countRows(COUNT_INVALID_POSTAL_RELATIONSHIPS_QUERY)
        );
    }

    @Test
    void preservesSharedPostalCodes() {
        Long count = jdbcTemplate.queryForObject(COUNT_SHARED_POSTAL_CODES_QUERY,
                Long.class,
                GeographyFixtureConstant.ELCHE_ID,
                GeographyFixtureConstant.EL_ALTET_POSTAL_CODE
        );

        assertEquals((long) GeographyFixtureConstant.EXPECTED_SHARED_POSTAL_LOCALITIES, count);
    }

    @Test
    void rejectsInvalidPostalCode() {
        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertPostalAssociation(
                        GeographyFixtureConstant.ELCHE_ID,
                        GeographyFixtureConstant.EL_ALTET_ID,
                        INVALID_POSTAL_CODE
                )
        );
    }

    @Test
    void rejectsLocalityFromDifferentMunicipality() {
        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertPostalAssociation(
                        GeographyFixtureConstant.ALICANTE_ID,
                        GeographyFixtureConstant.EL_ALTET_ID,
                        GeographyFixtureConstant.EL_ALTET_POSTAL_CODE
                )
        );
    }

    @Test
    void rejectsDuplicatePostalAssociation() {
        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertPostalAssociation(
                        GeographyFixtureConstant.ELCHE_ID,
                        GeographyFixtureConstant.EL_ALTET_ID,
                        GeographyFixtureConstant.EL_ALTET_POSTAL_CODE
                )
        );
    }

    private Long countRows(String query) {
        return jdbcTemplate.queryForObject(query, Long.class);
    }

    private void insertPostalAssociation(
            Long municipalityId,
            Long localityId,
            String postalCode
    ) {
        jdbcTemplate.update(INSERT_POSTAL_ASSOCIATION_QUERY,
                municipalityId,
                localityId,
                postalCode
        );
    }
}
