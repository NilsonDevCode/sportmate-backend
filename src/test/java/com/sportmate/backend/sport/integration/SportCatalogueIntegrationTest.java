package com.sportmate.backend.sport.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import com.sportmate.backend.sport.application.dto.SportDto;
import com.sportmate.backend.sport.application.service.SportCatalogueService;
import com.sportmate.backend.sport.constant.SportFixtureConstant;
import com.sportmate.backend.sport.domain.enumeration.SportCategoryEnum;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies Flyway data, enum mapping and database integrity in PostgreSQL. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
@Transactional
class SportCatalogueIntegrationTest {

    private static final String DATABASE_NAME_SQL = "SELECT current_database()";
    private static final String TEST_DATABASE_NAME = "sportmate_test";
    private static final String INSERT_SPORT_SQL = """
            INSERT INTO sports (id, code, name, category) VALUES (?, ?, ?, ?)
            """;
    private static final long UNKNOWN_SPORT_ID = 999_999L;
    private static final String NEW_CODE = "TEST_SPORT";
    private static final String NEW_NAME = "Test sport";
    private static final String DUPLICATE_NAME = "fútbol";
    private static final String INVALID_CATEGORY = "NOT_A_CATEGORY";
    private static final String INVALID_CODE = "invalid code";
    private static final String BLANK_NAME = " ";
    private static final String AEROBICS_NAME = "Aeróbic";

    private final SportCatalogueService catalogue;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    SportCatalogueIntegrationTest(SportCatalogueService catalogue, JdbcTemplate jdbcTemplate) {
        this.catalogue = catalogue;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void assertTestDatabase() {
        assertEquals(TEST_DATABASE_NAME, jdbcTemplate.queryForObject(DATABASE_NAME_SQL, String.class));
    }

    @Test
    void loadsAllSeededSportsWithUniqueIdentifiersAndCodes() {
        List<SportDto> sports = catalogue.listAll();
        assertEquals(SportFixtureConstant.SPORT_COUNT, sports.size());
        assertEquals(SportFixtureConstant.SPORT_COUNT, sports.stream().map(SportDto::id).distinct().count());
        assertEquals(SportFixtureConstant.SPORT_COUNT, sports.stream().map(SportDto::code).distinct().count());
    }

    @Test
    void loadsAllCategoriesWithDisplayNames() {
        List<SportDto> sports = catalogue.listAll();
        assertEquals(SportFixtureConstant.CATEGORY_COUNT, sports.stream().map(SportDto::category).distinct().count());
        assertEquals(SportFixtureConstant.CATEGORY_COUNT, SportCategoryEnum.values().length);
        assertTrue(sports.stream().allMatch(sport -> sport.categoryName().equals(sport.category().getDisplayName())));
    }

    @Test
    void resolvesKnownSportWithStableCodeAndSpanishName() {
        SportDto football = catalogue.requireExistingSport(SportFixtureConstant.FOOTBALL_ID);
        assertEquals(SportFixtureConstant.FOOTBALL_CODE, football.code());
        assertEquals(SportFixtureConstant.FOOTBALL_NAME, football.name());
        assertEquals(SportFixtureConstant.TEAM_CATEGORY, football.category().name());
        assertEquals(SportFixtureConstant.TEAM_CATEGORY_NAME, football.categoryName());
    }

    @Test
    void includesAerobicsInWellnessAndMovement() {
        SportDto aerobics = catalogue.listAll().stream()
                .filter(sport -> SportFixtureConstant.AEROBICS_CODE.equals(sport.code())).findFirst().orElseThrow();
        assertEquals(AEROBICS_NAME, aerobics.name());
        assertEquals(SportCategoryEnum.WELLNESS_MOVEMENT, aerobics.category());
    }

    @Test
    void rejectsUnknownSportReference() {
        assertInvalidReference(UNKNOWN_SPORT_ID);
    }

    @Test
    void rejectsMissingSportReference() {
        assertInvalidReference(null);
    }

    @Test
    void rejectsDuplicateTechnicalCodeInDatabase() {
        assertInvalidInsert(SportFixtureConstant.FOOTBALL_CODE, NEW_NAME, SportFixtureConstant.TEAM_CATEGORY);
    }

    @Test
    void rejectsCaseInsensitiveDuplicateNameInDatabase() {
        assertInvalidInsert(NEW_CODE, DUPLICATE_NAME, SportFixtureConstant.TEAM_CATEGORY);
    }

    @Test
    void rejectsUnknownCategoryInDatabase() {
        assertInvalidInsert(NEW_CODE, NEW_NAME, INVALID_CATEGORY);
    }

    @Test
    void rejectsMalformedCodeInDatabase() {
        assertInvalidInsert(INVALID_CODE, NEW_NAME, SportFixtureConstant.TEAM_CATEGORY);
    }

    @Test
    void rejectsBlankNameInDatabase() {
        assertInvalidInsert(NEW_CODE, BLANK_NAME, SportFixtureConstant.TEAM_CATEGORY);
    }

    private void assertInvalidReference(Long id) {
        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> catalogue.requireExistingSport(id));
        assertEquals(HttpStatus.BAD_REQUEST, failure.getStatusCode());
    }

    private void assertInvalidInsert(String code, String name, String category) {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_SPORT_SQL, UNKNOWN_SPORT_ID, code, name, category));
    }
}
