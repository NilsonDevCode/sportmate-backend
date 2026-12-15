package com.sportmate.backend.geography.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies geographical catalogue migrations and database integrity.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class GeographyCatalogueIntegrationTest {

    private static final long EXPECTED_COUNTRIES = 1L;
    private static final long EXPECTED_COMMUNITIES = 19L;
    private static final long EXPECTED_PROVINCES = 52L;
    private static final long EXPECTED_MUNICIPALITIES = 8_132L;
    private static final long EXPECTED_LOCALITIES = 72_126L;
    private static final long EXPECTED_POSTAL_ASSOCIATIONS = 19_967L;
    private static final long EXPECTED_DISTINCT_POSTAL_CODES = 10_412L;
    private static final long EXPECTED_INVALID_RECORDS = 0L;
    private static final long EXPECTED_SHARED_POSTAL_LOCALITIES = 3L;

    private static final long ELCHE_ID = 3_065L;
    private static final long EL_ALTET_ID = 3_065_000_400L;
    private static final long ALICANTE_ID = 3_014L;

    private static final String EL_ALTET_POSTAL_CODE = "03195";
    private static final String INVALID_POSTAL_CODE = "3195";

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    GeographyCatalogueIntegrationTest(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    void importsCountries() {
        assertEquals(
                EXPECTED_COUNTRIES,
                countRows("SELECT COUNT(*) FROM countries")
        );
    }

    @Test
    void importsAutonomousCommunities() {
        assertEquals(
                EXPECTED_COMMUNITIES,
                countRows("SELECT COUNT(*) FROM autonomous_communities")
        );
    }

    @Test
    void importsProvinces() {
        assertEquals(
                EXPECTED_PROVINCES,
                countRows("SELECT COUNT(*) FROM provinces")
        );
    }

    @Test
    void importsMunicipalities() {
        assertEquals(
                EXPECTED_MUNICIPALITIES,
                countRows("SELECT COUNT(*) FROM municipalities")
        );
    }

    @Test
    void importsLocalities() {
        assertEquals(
                EXPECTED_LOCALITIES,
                countRows("SELECT COUNT(*) FROM localities")
        );
    }

    @Test
    void importsPostalAssociations() {
        assertEquals(
                EXPECTED_POSTAL_ASSOCIATIONS,
                countRows("SELECT COUNT(*) FROM locality_postal_codes")
        );
    }

    @Test
    void importsDistinctPostalCodes() {
        assertEquals(
                EXPECTED_DISTINCT_POSTAL_CODES,
                countRows("""
                        SELECT COUNT(DISTINCT postal_code)
                        FROM locality_postal_codes
                        """)
        );
    }

    @Test
    void preservesValidMunicipalityRelationships() {
        assertEquals(
                EXPECTED_INVALID_RECORDS,
                countRows("""
                        SELECT COUNT(*)
                        FROM localities l
                        LEFT JOIN municipalities m
                            ON m.id = l.municipality_id
                        WHERE m.id IS NULL
                        """)
        );
    }

    @Test
    void preservesValidPostalRelationships() {
        assertEquals(
                EXPECTED_INVALID_RECORDS,
                countRows("""
                        SELECT COUNT(*)
                        FROM locality_postal_codes pc
                        LEFT JOIN localities l
                            ON l.id = pc.locality_id
                            AND l.municipality_id = pc.municipality_id
                        WHERE pc.locality_id IS NOT NULL
                            AND l.id IS NULL
                        """)
        );
    }

    @Test
    void preservesSharedPostalCodes() {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM locality_postal_codes
                WHERE municipality_id = ?
                    AND postal_code = ?
                    AND locality_id IS NOT NULL
                """,
                Long.class,
                ELCHE_ID,
                EL_ALTET_POSTAL_CODE
        );

        assertEquals(EXPECTED_SHARED_POSTAL_LOCALITIES, count);
    }

    @Test
    void rejectsInvalidPostalCode() {
        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertPostalAssociation(
                        ELCHE_ID,
                        EL_ALTET_ID,
                        INVALID_POSTAL_CODE
                )
        );
    }

    @Test
    void rejectsLocalityFromDifferentMunicipality() {
        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertPostalAssociation(
                        ALICANTE_ID,
                        EL_ALTET_ID,
                        EL_ALTET_POSTAL_CODE
                )
        );
    }

    @Test
    void rejectsDuplicatePostalAssociation() {
        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertPostalAssociation(
                        ELCHE_ID,
                        EL_ALTET_ID,
                        EL_ALTET_POSTAL_CODE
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
        jdbcTemplate.update("""
                INSERT INTO locality_postal_codes (
                    municipality_id,
                    locality_id,
                    postal_code
                )
                VALUES (?, ?, ?)
                """,
                municipalityId,
                localityId,
                postalCode
        );
    }
}