package com.sportmate.backend.geography.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies geographical REST endpoints using the real catalogue.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class GeographyControllerIntegrationTest {

    private static final String BASE_PATH = "/api/v1/geography";
    private static final String SEARCH_PATH = BASE_PATH + "/search";

    private static final String QUERY_PARAMETER = "query";
    private static final String MUNICIPALITY_PARAMETER = "municipalityId";
    private static final String PAGE_PARAMETER = "page";
    private static final String SIZE_PARAMETER = "size";

    private static final String ELCHE_ID = "3065";
    private static final String ALICANTE_ID = "3014";
    private static final String ELCHE_POSTAL_CODE = "03201";
    private static final String EL_ALTET_POSTAL_CODE = "03195";

    private static final String EL_ALTET_NAME = "El Altet";
    private static final String BALSARES_NAME = "Els Bassars / Balsares";
    private static final String ARENALES_NAME = "Los Arenales del Sol";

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
                .build();
    }

    @Test
    void returnsCountries() throws Exception {
        mockMvc.perform(get(BASE_PATH + "/countries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("ES"))
                .andExpect(jsonPath("$[0].name").value("España"));
    }

    @Test
    void returnsAutonomousCommunities() throws Exception {
        mockMvc.perform(get(BASE_PATH + "/communities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(19)))
                .andExpect(jsonPath("$[*].name", hasItems(
                        "Comunitat Valenciana",
                        "Ceuta",
                        "Melilla"
                )));
    }

    @Test
    void returnsProvincesByCommunity() throws Exception {
        mockMvc.perform(get(BASE_PATH + "/communities/10/provinces"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].code", hasItems(
                        "03",
                        "12",
                        "46"
                )));
    }

    @Test
    void returnsMunicipalitiesByProvince() throws Exception {
        mockMvc.perform(get(BASE_PATH + "/provinces/3/municipalities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", hasItem("03065")));
    }

    @Test
    void returnsLocalitiesByMunicipality() throws Exception {
        mockMvc.perform(get(
                        BASE_PATH + "/municipalities/3065/localities"
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItems(
                        EL_ALTET_NAME,
                        BALSARES_NAME,
                        ARENALES_NAME,
                        "Torrellano"
                )));
    }

    @Test
    void returnsMunicipalityPostalCodes() throws Exception {
        mockMvc.perform(get(
                        BASE_PATH + "/municipalities/3065/postal-codes"
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItems(
                        ELCHE_POSTAL_CODE,
                        EL_ALTET_POSTAL_CODE
                )));
    }

    @Test
    void returnsLocalityPostalCodes() throws Exception {
        mockMvc.perform(get(
                        BASE_PATH + "/localities/3065000400/postal-codes"
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItem(EL_ALTET_POSTAL_CODE)));
    }

    @Test
    void searchesMunicipalityByName() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "Elche"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[*].municipalityCode",
                        hasItem("03065")));
    }

    @Test
    void searchesLocalityByExactName() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "El Altet"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[*].localityName",
                        hasItem(EL_ALTET_NAME)));
    }

    @Test
    void searchesLocalityByPartialName() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "altet")
                        .param(MUNICIPALITY_PARAMETER, ELCHE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[*].localityName",
                        hasItem(EL_ALTET_NAME)));
    }

    @Test
    void searchesIgnoringUppercaseAndDiacritics() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "ALGORÓS")
                        .param(MUNICIPALITY_PARAMETER, ELCHE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[*].localityName",
                        hasItem("Algorós")));
    }

    @Test
    void searchesLocalityByAlternativeName() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "L'Altet")
                        .param(MUNICIPALITY_PARAMETER, ELCHE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[*].localityName",
                        hasItem(EL_ALTET_NAME)));
    }

    @Test
    void searchesBalsaresBySpanishName() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "Balsares")
                        .param(MUNICIPALITY_PARAMETER, ELCHE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[*].localityName",
                        hasItem(BALSARES_NAME)));
    }

    @Test
    void searchesSharedPostalCode() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, EL_ALTET_POSTAL_CODE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results", hasSize(3)))
                .andExpect(jsonPath("$.results[*].localityName", hasItems(
                        EL_ALTET_NAME,
                        BALSARES_NAME,
                        ARENALES_NAME
                )));
    }

    @Test
    void returnsMunicipalityWhenLocalityIsUnknown() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "01320"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results", hasSize(1)))
                .andExpect(jsonPath("$.results[0].type")
                        .value("MUNICIPALITY"))
                .andExpect(jsonPath("$.results[0].municipalityCode")
                        .value("01043"))
                .andExpect(jsonPath("$.results[0].localityId")
                        .doesNotExist());
    }

    @Test
    void restrictsSearchToSelectedMunicipality() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, EL_ALTET_POSTAL_CODE)
                        .param(MUNICIPALITY_PARAMETER, ALICANTE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results", hasSize(0)));
    }

    @Test
    void paginatesSearchResults() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, EL_ALTET_POSTAL_CODE)
                        .param(PAGE_PARAMETER, "0")
                        .param(SIZE_PARAMETER, "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results", hasSize(2)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.hasMore").value(true));
    }

    @Test
    void returnsLastSearchPage() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, EL_ALTET_POSTAL_CODE)
                        .param(PAGE_PARAMETER, "1")
                        .param(SIZE_PARAMETER, "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results", hasSize(1)))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.hasMore").value(false));
    }

    @Test
    void returnsEmptyResultsForUnknownLocation() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "zzzzzzzzzz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results", hasSize(0)))
                .andExpect(jsonPath("$.hasMore").value(false));
    }

    @Test
    void rejectsEmptyQuery() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsShortQuery() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "a"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsIncompletePostalCode() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "0319"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsNegativePage() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "Elche")
                        .param(PAGE_PARAMETER, "-1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsExcessivePageSize() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "Elche")
                        .param(SIZE_PARAMETER, "51"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidMunicipalityIdentifier() throws Exception {
        mockMvc.perform(get(SEARCH_PATH)
                        .param(QUERY_PARAMETER, "Elche")
                        .param(MUNICIPALITY_PARAMETER, "0"))
                .andExpect(status().isBadRequest());
    }
}