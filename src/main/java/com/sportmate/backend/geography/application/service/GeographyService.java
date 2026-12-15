package com.sportmate.backend.geography.application.service;

import com.sportmate.backend.geography.application.dto.GeographyOptionDto;
import com.sportmate.backend.geography.application.dto.GeographySearchResponseDto;
import com.sportmate.backend.geography.application.dto.GeographySearchResultDto;
import com.sportmate.backend.geography.application.dto.LocalityOptionDto;
import com.sportmate.backend.geography.application.mapper.GeographyMapper;
import com.sportmate.backend.geography.constant.GeographySearchConstant;
import com.sportmate.backend.geography.infrastructure.persistence.projection.GeographySearchProjection;
import com.sportmate.backend.geography.infrastructure.persistence.repository.GeographyRepository;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Provides geographical catalogue and search operations.
 */
@Service
@Transactional(readOnly = GeographyService.READ_ONLY_TRANSACTION)
public class GeographyService {

    private static final int MIN_QUERY_LENGTH = 2;
    private static final int MAX_QUERY_LENGTH = 100;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_PAGE = 10_000;
    private static final int MIN_PAGE_SIZE = 1;
    private static final int FIRST_PAGE = 0;
    private static final int EXTRA_SEARCH_RESULT = 1;

    static final boolean READ_ONLY_TRANSACTION = true;

    private static final String INVALID_QUERY_MESSAGE = "Invalid geographical search query";
    private static final String SHORT_QUERY_MESSAGE = "Search query must contain at least two characters";
    private static final String INVALID_POSTAL_CODE_MESSAGE = "Postal code must contain five digits";
    private static final String INVALID_PAGINATION_MESSAGE = "Invalid geographical search pagination";
    private static final String INVALID_MUNICIPALITY_ID_MESSAGE = "Invalid municipality identifier";

    private static final Pattern POSTAL_CODE_PATTERN =
            Pattern.compile("[0-9]{" + GeographySearchConstant.POSTAL_CODE_LENGTH + "}");

    private static final Pattern NUMERIC_QUERY_PATTERN =
            Pattern.compile("[0-9]+");

    private final GeographyRepository repository;
    private final GeographyMapper mapper;
    private final GeographySearchNormalizer normalizer;

    public GeographyService(
            GeographyRepository repository,
            GeographyMapper mapper,
            GeographySearchNormalizer normalizer
    ) {
        this.repository = repository;
        this.mapper = mapper;
        this.normalizer = normalizer;
    }

    public List<GeographyOptionDto> getCountries() {
        return repository.findCountries();
    }

    public List<GeographyOptionDto> getCommunities() {
        return repository.findCommunities();
    }

    public List<GeographyOptionDto> getProvinces(Long communityId) {
        return repository.findProvinces(communityId);
    }

    public List<GeographyOptionDto> getMunicipalities(Long provinceId) {
        return repository.findMunicipalities(provinceId);
    }

    public List<LocalityOptionDto> getLocalities(Long municipalityId) {
        return repository.findLocalities(municipalityId);
    }

    public List<String> getLocalityPostalCodes(Long localityId) {
        return repository.findLocalityPostalCodes(localityId);
    }

    public List<String> getMunicipalityPostalCodes(Long municipalityId) {
        return repository.findMunicipalityPostalCodes(municipalityId);
    }

    public GeographySearchResponseDto search(
            String query,
            Long municipalityId,
            int page,
            int size
    ) {
        validateQueryLength(query);
        validatePagination(page, size);

        String normalizedQuery = normalizer.normalize(query);

        validateNormalizedQuery(normalizedQuery);

        List<GeographySearchProjection> projections = repository.search(
                normalizedQuery,
                isPostalCode(normalizedQuery),
                resolveMunicipalityId(municipalityId),
                size + EXTRA_SEARCH_RESULT,
                (long) page * size
        );

        return createSearchResponse(projections, page, size);
    }

    private void validateQueryLength(String query) {
        if (query == null || query.length() > MAX_QUERY_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    INVALID_QUERY_MESSAGE
            );
        }
    }

    private void validateNormalizedQuery(String query) {
        if (query.length() < MIN_QUERY_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    SHORT_QUERY_MESSAGE
            );
        }

        if (NUMERIC_QUERY_PATTERN.matcher(query).matches()
                && !isPostalCode(query)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    INVALID_POSTAL_CODE_MESSAGE
            );
        }
    }

    private void validatePagination(int page, int size) {
        if (page < FIRST_PAGE || page > MAX_PAGE
                || size < MIN_PAGE_SIZE || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    INVALID_PAGINATION_MESSAGE
            );
        }
    }

    private Long resolveMunicipalityId(Long municipalityId) {
        if (municipalityId == null) {
            return GeographySearchConstant.ALL_MUNICIPALITIES;
        }

        if (municipalityId <= GeographySearchConstant.ALL_MUNICIPALITIES) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    INVALID_MUNICIPALITY_ID_MESSAGE
            );
        }

        return municipalityId;
    }

    private boolean isPostalCode(String query) {
        return POSTAL_CODE_PATTERN.matcher(query).matches();
    }

    private GeographySearchResponseDto createSearchResponse(
            List<GeographySearchProjection> projections,
            int page,
            int size
    ) {
        boolean hasMore = projections.size() > size;

        List<GeographySearchResultDto> results = projections.stream()
                .limit(size)
                .map(mapper::toDto)
                .toList();

        return new GeographySearchResponseDto(
                results,
                page,
                size,
                hasMore
        );
    }
}
