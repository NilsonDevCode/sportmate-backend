package com.sportmate.backend.geography.presentation.controller;

import com.sportmate.backend.geography.application.dto.GeographyOptionDto;
import com.sportmate.backend.geography.application.dto.GeographySearchResponseDto;
import com.sportmate.backend.geography.application.dto.LocalityOptionDto;
import com.sportmate.backend.geography.application.service.GeographyService;
import com.sportmate.backend.geography.presentation.constant.GeographyApiConstant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes geographical catalogue and search endpoints.
 */
@RestController
@RequestMapping(GeographyApiConstant.BASE_PATH)
public class GeographyController {

    private static final boolean MUNICIPALITY_PARAMETER_REQUIRED = false;

    private final GeographyService service;

    public GeographyController(GeographyService service) {
        this.service = service;
    }

    @GetMapping(GeographyApiConstant.COUNTRIES_PATH)
    public List<GeographyOptionDto> getCountries() {
        return service.getCountries();
    }

    @GetMapping(GeographyApiConstant.COMMUNITIES_PATH)
    public List<GeographyOptionDto> getCommunities() {
        return service.getCommunities();
    }

    @GetMapping(GeographyApiConstant.COMMUNITY_PROVINCES_PATH)
    public List<GeographyOptionDto> getProvinces(
            @PathVariable(GeographyApiConstant.COMMUNITY_ID_PARAMETER) Long communityId
    ) {
        return service.getProvinces(communityId);
    }

    @GetMapping(GeographyApiConstant.PROVINCE_MUNICIPALITIES_PATH)
    public List<GeographyOptionDto> getMunicipalities(
            @PathVariable(GeographyApiConstant.PROVINCE_ID_PARAMETER) Long provinceId
    ) {
        return service.getMunicipalities(provinceId);
    }

    @GetMapping(GeographyApiConstant.MUNICIPALITY_LOCALITIES_PATH)
    public List<LocalityOptionDto> getLocalities(
            @PathVariable(GeographyApiConstant.MUNICIPALITY_ID_PARAMETER) Long municipalityId
    ) {
        return service.getLocalities(municipalityId);
    }

    @GetMapping(GeographyApiConstant.MUNICIPALITY_POSTAL_CODES_PATH)
    public List<String> getMunicipalityPostalCodes(
            @PathVariable(GeographyApiConstant.MUNICIPALITY_ID_PARAMETER) Long municipalityId
    ) {
        return service.getMunicipalityPostalCodes(municipalityId);
    }

    @GetMapping(GeographyApiConstant.LOCALITY_POSTAL_CODES_PATH)
    public List<String> getLocalityPostalCodes(
            @PathVariable(GeographyApiConstant.LOCALITY_ID_PARAMETER) Long localityId
    ) {
        return service.getLocalityPostalCodes(localityId);
    }

    @GetMapping(GeographyApiConstant.SEARCH_PATH)
    public GeographySearchResponseDto search(
            @RequestParam(GeographyApiConstant.QUERY_PARAMETER) String query,
            @RequestParam(
                    name = GeographyApiConstant.MUNICIPALITY_ID_PARAMETER,
                    required = MUNICIPALITY_PARAMETER_REQUIRED
            ) Long municipalityId,
            @RequestParam(
                    name = GeographyApiConstant.PAGE_PARAMETER,
                    defaultValue = GeographyApiConstant.DEFAULT_PAGE
            ) int page,
            @RequestParam(
                    name = GeographyApiConstant.SIZE_PARAMETER,
                    defaultValue = GeographyApiConstant.DEFAULT_PAGE_SIZE
            ) int size
    ) {
        return service.search(query, municipalityId, page, size);
    }
}
