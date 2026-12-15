package com.sportmate.backend.geography.presentation.controller;

import com.sportmate.backend.geography.application.dto.GeographyOptionDto;
import com.sportmate.backend.geography.application.dto.GeographySearchResponseDto;
import com.sportmate.backend.geography.application.dto.LocalityOptionDto;
import com.sportmate.backend.geography.application.service.GeographyService;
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
@RequestMapping("/api/v1/geography")
public class GeographyController {

    private static final String DEFAULT_PAGE = "0";
    private static final String DEFAULT_PAGE_SIZE = "20";

    private final GeographyService service;

    public GeographyController(GeographyService service) {
        this.service = service;
    }

    @GetMapping("/countries")
    public List<GeographyOptionDto> getCountries() {
        return service.getCountries();
    }

    @GetMapping("/communities")
    public List<GeographyOptionDto> getCommunities() {
        return service.getCommunities();
    }

    @GetMapping("/communities/{communityId}/provinces")
    public List<GeographyOptionDto> getProvinces(
            @PathVariable("communityId") Long communityId
    ) {
        return service.getProvinces(communityId);
    }

    @GetMapping("/provinces/{provinceId}/municipalities")
    public List<GeographyOptionDto> getMunicipalities(
            @PathVariable("provinceId") Long provinceId
    ) {
        return service.getMunicipalities(provinceId);
    }

    @GetMapping("/municipalities/{municipalityId}/localities")
    public List<LocalityOptionDto> getLocalities(
            @PathVariable("municipalityId") Long municipalityId
    ) {
        return service.getLocalities(municipalityId);
    }

    @GetMapping("/municipalities/{municipalityId}/postal-codes")
    public List<String> getMunicipalityPostalCodes(
            @PathVariable("municipalityId") Long municipalityId
    ) {
        return service.getMunicipalityPostalCodes(municipalityId);
    }

    @GetMapping("/localities/{localityId}/postal-codes")
    public List<String> getLocalityPostalCodes(
            @PathVariable("localityId") Long localityId
    ) {
        return service.getLocalityPostalCodes(localityId);
    }

    @GetMapping("/search")
    public GeographySearchResponseDto search(
            @RequestParam("query") String query,
            @RequestParam(
                    name = "municipalityId",
                    required = false
            ) Long municipalityId,
            @RequestParam(
                    name = "page",
                    defaultValue = DEFAULT_PAGE
            ) int page,
            @RequestParam(
                    name = "size",
                    defaultValue = DEFAULT_PAGE_SIZE
            ) int size
    ) {
        return service.search(query, municipalityId, page, size);
    }
}