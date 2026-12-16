package com.sportmate.backend.geography.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import com.sportmate.backend.geography.constant.GeographyFixtureConstant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies geographical REST endpoints using the real catalogue.
 */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class GeographyControllerIntegrationTest {

    private static final String BASE_PATH = "/api/v1/geography";
    private static final String SEARCH_PATH = BASE_PATH + "/search";

    private static final String QUERY_PARAMETER = "query";
    private static final String MUNICIPALITY_PARAMETER = "municipalityId";
    private static final String PAGE_PARAMETER = "page";
    private static final String SIZE_PARAMETER = "size";

    private static final String ELCHE_ID = Long.toString(GeographyFixtureConstant.ELCHE_ID);
    private static final String ALICANTE_ID = Long.toString(GeographyFixtureConstant.ALICANTE_ID);
    private static final String COUNTRIES_PATH = BASE_PATH + "/countries";
    private static final String COMMUNITIES_PATH = BASE_PATH + "/communities";
    private static final String VALENCIAN_PROVINCES_PATH = BASE_PATH + "/communities/10/provinces";
    private static final String ALICANTE_MUNICIPALITIES_PATH = BASE_PATH + "/provinces/3/municipalities";
    private static final String ELCHE_LOCALITIES_PATH =
            BASE_PATH + "/municipalities/" + ELCHE_ID + "/localities";
    private static final String ELCHE_POSTAL_CODES_PATH =
            BASE_PATH + "/municipalities/" + ELCHE_ID + "/postal-codes";
    private static final String EL_ALTET_POSTAL_CODES_PATH =
            BASE_PATH + "/localities/" + GeographyFixtureConstant.EL_ALTET_ID + "/postal-codes";

    private static final String ROOT_JSON_PATH = "$";
    private static final String FIRST_CODE_JSON_PATH = "$[0].code";
    private static final String FIRST_NAME_JSON_PATH = "$[0].name";
    private static final String NAMES_JSON_PATH = "$[*].name";
    private static final String CODES_JSON_PATH = "$[*].code";
    private static final String RESULT_MUNICIPALITY_CODES_JSON_PATH = "$.results[*].municipalityCode";
    private static final String RESULT_LOCALITY_NAMES_JSON_PATH = "$.results[*].localityName";
    private static final String RESULTS_JSON_PATH = "$.results";
    private static final String FIRST_RESULT_TYPE_JSON_PATH = "$.results[0].type";
    private static final String FIRST_RESULT_MUNICIPALITY_CODE_JSON_PATH = "$.results[0].municipalityCode";
    private static final String FIRST_RESULT_LOCALITY_ID_JSON_PATH = "$.results[0].localityId";
    private static final String PAGE_JSON_PATH = "$.page";
    private static final String SIZE_JSON_PATH = "$.size";
    private static final String HAS_MORE_JSON_PATH = "$.hasMore";

    private static final String SPAIN_CODE = "ES";
    private static final String SPAIN_NAME = "España";
    private static final String VALENCIAN_COMMUNITY_NAME = "Comunitat Valenciana";
    private static final String CEUTA_NAME = "Ceuta";
    private static final String MELILLA_NAME = "Melilla";
    private static final String ALICANTE_PROVINCE_CODE = "03";
    private static final String CASTELLON_PROVINCE_CODE = "12";
    private static final String VALENCIA_PROVINCE_CODE = "46";
    private static final String ELCHE_MUNICIPALITY_CODE = "03065";
    private static final String TORRELLANO_NAME = "Torrellano";
    private static final String ELCHE_NAME = "Elche";
    private static final String PARTIAL_ALTET_NAME = "altet";
    private static final String UPPERCASE_ALGOROS_NAME = "ALGORÓS";
    private static final String BALSARES_ALIAS = "Balsares";
    private static final String MUNICIPALITY_ONLY_POSTAL_CODE = "01320";
    private static final String MUNICIPALITY_RESULT_TYPE = "MUNICIPALITY";
    private static final String MUNICIPALITY_ONLY_RESULT_CODE = "01043";
    private static final String UNKNOWN_LOCATION_QUERY = "zzzzzzzzzz";
    private static final String EMPTY_QUERY = "";
    private static final String SHORT_QUERY = "a";
    private static final String INCOMPLETE_POSTAL_CODE = "0319";
    private static final String NEGATIVE_PAGE_PARAMETER = "-1";
    private static final String EXCESSIVE_PAGE_SIZE_PARAMETER = "51";

    private static final int EXPECTED_VALENCIAN_PROVINCES = 3;
    private static final int EXPECTED_EMPTY_RESULTS = 0;
    private static final int EXPECTED_SINGLE_RESULT = 1;
    private static final int FIRST_PAGE = 0;
    private static final int LAST_PAGE = 1;
    private static final int PAGE_SIZE = 2;
    private static final boolean HAS_MORE_RESULTS = true;
    private static final boolean HAS_NO_MORE_RESULTS = false;

    private static final String FIRST_PAGE_PARAMETER = Integer.toString(FIRST_PAGE);
    private static final String LAST_PAGE_PARAMETER = Integer.toString(LAST_PAGE);
    private static final String PAGINATION_SIZE_PARAMETER = Integer.toString(PAGE_SIZE);
    private static final String INVALID_MUNICIPALITY_ID = "0";

    private final WebApplicationContext applicationContext;

    private MockMvc mockMvc;

    @Autowired
    GeographyControllerIntegrationTest(
            WebApplicationContext applicationContext
    ) {
        this.applicationContext = applicationContext;
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(applicationContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    void returnsCountries() throws Exception {
        mockMvc.perform(get(COUNTRIES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath(ROOT_JSON_PATH, hasSize(GeographyFixtureConstant.EXPECTED_COUNTRIES)))
                .andExpect(jsonPath(FIRST_CODE_JSON_PATH).value(SPAIN_CODE))
                .andExpect(jsonPath(FIRST_NAME_JSON_PATH).value(SPAIN_NAME));
    }

    @Test
    void returnsAutonomousCommunities() throws Exception {
        mockMvc.perform(get(COMMUNITIES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath(ROOT_JSON_PATH, hasSize(GeographyFixtureConstant.EXPECTED_COMMUNITIES)))
                .andExpect(jsonPath(NAMES_JSON_PATH, hasItems(
                        VALENCIAN_COMMUNITY_NAME,
                        CEUTA_NAME,
                        MELILLA_NAME
                )));
    }

    @Test
    void returnsProvincesByCommunity() throws Exception {
        mockMvc.perform(get(VALENCIAN_PROVINCES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath(ROOT_JSON_PATH, hasSize(EXPECTED_VALENCIAN_PROVINCES)))
                .andExpect(jsonPath(CODES_JSON_PATH, hasItems(
                        ALICANTE_PROVINCE_CODE,
                        CASTELLON_PROVINCE_CODE,
                        VALENCIA_PROVINCE_CODE
                )));
    }

    @Test
    void returnsMunicipalitiesByProvince() throws Exception {
        mockMvc.perform(get(ALICANTE_MUNICIPALITIES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath(CODES_JSON_PATH, hasItem(ELCHE_MUNICIPALITY_CODE)));
    }

    @Test
    void returnsLocalitiesByMunicipality() throws Exception {
        mockMvc.perform(get(ELCHE_LOCALITIES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath(NAMES_JSON_PATH, hasItems(
                        GeographyFixtureConstant.EL_ALTET_NAME,
                        GeographyFixtureConstant.BALSARES_NAME,
                        GeographyFixtureConstant.ARENALES_NAME,
                        TORRELLANO_NAME
                )));
    }

    @Test
    void returnsMunicipalityPostalCodes() throws Exception {
        mockMvc.perform(get(ELCHE_POSTAL_CODES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath(ROOT_JSON_PATH, hasItems(
                        GeographyFixtureConstant.ELCHE_POSTAL_CODE,
                        GeographyFixtureConstant.EL_ALTET_POSTAL_CODE
                )));
    }

    @Test
    void returnsLocalityPostalCodes() throws Exception {
        mockMvc.perform(get(EL_ALTET_POSTAL_CODES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath(ROOT_JSON_PATH, hasItem(GeographyFixtureConstant.EL_ALTET_POSTAL_CODE)));
    }

    @Test
    void searchesMunicipalityByName() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, ELCHE_NAME))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULT_MUNICIPALITY_CODES_JSON_PATH,
                        hasItem(ELCHE_MUNICIPALITY_CODE)));
    }

    @Test
    void searchesLocalityByExactName() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, GeographyFixtureConstant.EL_ALTET_NAME))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULT_LOCALITY_NAMES_JSON_PATH,
                        hasItem(GeographyFixtureConstant.EL_ALTET_NAME)));
    }

    @Test
    void searchesLocalityByPartialName() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, PARTIAL_ALTET_NAME)
                        .param(MUNICIPALITY_PARAMETER, ELCHE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULT_LOCALITY_NAMES_JSON_PATH,
                        hasItem(GeographyFixtureConstant.EL_ALTET_NAME)));
    }

    @Test
    void searchesIgnoringUppercaseAndDiacritics() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, UPPERCASE_ALGOROS_NAME)
                        .param(MUNICIPALITY_PARAMETER, ELCHE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULT_LOCALITY_NAMES_JSON_PATH,
                        hasItem(GeographyFixtureConstant.ALGOROS_NAME)));
    }

    @Test
    void searchesLocalityByAlternativeName() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, GeographyFixtureConstant.ALTET_ALIAS)
                        .param(MUNICIPALITY_PARAMETER, ELCHE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULT_LOCALITY_NAMES_JSON_PATH,
                        hasItem(GeographyFixtureConstant.EL_ALTET_NAME)));
    }

    @Test
    void searchesBalsaresBySpanishName() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, BALSARES_ALIAS)
                        .param(MUNICIPALITY_PARAMETER, ELCHE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULT_LOCALITY_NAMES_JSON_PATH,
                        hasItem(GeographyFixtureConstant.BALSARES_NAME)));
    }

    @Test
    void searchesSharedPostalCode() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, GeographyFixtureConstant.EL_ALTET_POSTAL_CODE))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULTS_JSON_PATH, hasSize(GeographyFixtureConstant.EXPECTED_SHARED_POSTAL_LOCALITIES)))
                .andExpect(jsonPath(RESULT_LOCALITY_NAMES_JSON_PATH, hasItems(
                        GeographyFixtureConstant.EL_ALTET_NAME,
                        GeographyFixtureConstant.BALSARES_NAME,
                        GeographyFixtureConstant.ARENALES_NAME
                )));
    }

    @Test
    void returnsMunicipalityWhenLocalityIsUnknown() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, MUNICIPALITY_ONLY_POSTAL_CODE))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULTS_JSON_PATH, hasSize(EXPECTED_SINGLE_RESULT)))
                .andExpect(jsonPath(FIRST_RESULT_TYPE_JSON_PATH)
                        .value(MUNICIPALITY_RESULT_TYPE))
                .andExpect(jsonPath(FIRST_RESULT_MUNICIPALITY_CODE_JSON_PATH)
                        .value(MUNICIPALITY_ONLY_RESULT_CODE))
                .andExpect(jsonPath(FIRST_RESULT_LOCALITY_ID_JSON_PATH)
                        .doesNotExist());
    }

    @Test
    void restrictsSearchToSelectedMunicipality() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, GeographyFixtureConstant.EL_ALTET_POSTAL_CODE)
                        .param(MUNICIPALITY_PARAMETER, ALICANTE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULTS_JSON_PATH, hasSize(EXPECTED_EMPTY_RESULTS)));
    }

    @Test
    void paginatesSearchResults() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, GeographyFixtureConstant.EL_ALTET_POSTAL_CODE)
                        .param(PAGE_PARAMETER, FIRST_PAGE_PARAMETER)
                        .param(SIZE_PARAMETER, PAGINATION_SIZE_PARAMETER))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULTS_JSON_PATH, hasSize(PAGE_SIZE)))
                .andExpect(jsonPath(PAGE_JSON_PATH).value(FIRST_PAGE))
                .andExpect(jsonPath(SIZE_JSON_PATH).value(PAGE_SIZE))
                .andExpect(jsonPath(HAS_MORE_JSON_PATH).value(HAS_MORE_RESULTS));
    }

    @Test
    void returnsLastSearchPage() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, GeographyFixtureConstant.EL_ALTET_POSTAL_CODE)
                        .param(PAGE_PARAMETER, LAST_PAGE_PARAMETER)
                        .param(SIZE_PARAMETER, PAGINATION_SIZE_PARAMETER))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULTS_JSON_PATH, hasSize(EXPECTED_SINGLE_RESULT)))
                .andExpect(jsonPath(PAGE_JSON_PATH).value(LAST_PAGE))
                .andExpect(jsonPath(HAS_MORE_JSON_PATH).value(HAS_NO_MORE_RESULTS));
    }

    @Test
    void returnsEmptyResultsForUnknownLocation() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, UNKNOWN_LOCATION_QUERY))
                .andExpect(status().isOk())
                .andExpect(jsonPath(RESULTS_JSON_PATH, hasSize(EXPECTED_EMPTY_RESULTS)))
                .andExpect(jsonPath(HAS_MORE_JSON_PATH).value(HAS_NO_MORE_RESULTS));
    }

    @Test
    void rejectsEmptyQuery() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, EMPTY_QUERY))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsShortQuery() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, SHORT_QUERY))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsIncompletePostalCode() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, INCOMPLETE_POSTAL_CODE))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsNegativePage() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, ELCHE_NAME)
                        .param(PAGE_PARAMETER, NEGATIVE_PAGE_PARAMETER))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsExcessivePageSize() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, ELCHE_NAME)
                        .param(SIZE_PARAMETER, EXCESSIVE_PAGE_SIZE_PARAMETER))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidMunicipalityIdentifier() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, ELCHE_NAME)
                        .param(MUNICIPALITY_PARAMETER, INVALID_MUNICIPALITY_ID))
                .andExpect(status().isBadRequest());
    }
}
