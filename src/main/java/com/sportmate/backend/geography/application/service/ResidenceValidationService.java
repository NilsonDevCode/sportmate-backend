package com.sportmate.backend.geography.application.service;

import com.sportmate.backend.geography.constant.GeographySearchConstant;
import com.sportmate.backend.geography.infrastructure.persistence.repository.ResidenceValidationRepository;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Validates territorial relationships for a user's residence.
 */
@Service
@Transactional(
        readOnly = ResidenceValidationService.READ_ONLY_TRANSACTION
)
public class ResidenceValidationService {

    static final boolean READ_ONLY_TRANSACTION = true;

    private static final long NO_MATCHES = 0L;

    private static final String INVALID_MUNICIPALITY_MESSAGE =
            "The selected municipality does not exist";

    private static final String INVALID_LOCALITY_MESSAGE =
            "The selected locality does not belong to the municipality";

    private static final String INVALID_POSTAL_CODE_MESSAGE =
            "Invalid postal code";

    private static final String INVALID_POSTAL_RELATIONSHIP_MESSAGE =
            "The postal code does not match the selected residence";

    private static final Pattern POSTAL_CODE_PATTERN =
            Pattern.compile(
                    "[0-9]{" +
                            GeographySearchConstant.POSTAL_CODE_LENGTH +
                            "}"
            );

    private final ResidenceValidationRepository repository;

    public ResidenceValidationService(
            ResidenceValidationRepository repository
    ) {
        this.repository = repository;
    }

    public void validateResidence(
            Long municipalityId,
            Long localityId,
            String postalCode
    ) {
        validateMunicipality(municipalityId);
        validateLocality(municipalityId, localityId);
        validatePostalCode(municipalityId, localityId, postalCode);
    }

    private void validateMunicipality(Long municipalityId) {
        if (municipalityId == null
                || !repository.existsById(municipalityId)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    INVALID_MUNICIPALITY_MESSAGE
            );
        }
    }

    private void validateLocality(
            Long municipalityId,
            Long localityId
    ) {
        if (localityId == null) {
            return;
        }

        if (repository.countLocalityByMunicipality(
                municipalityId,
                localityId
        ) == NO_MATCHES) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    INVALID_LOCALITY_MESSAGE
            );
        }
    }

    private void validatePostalCode(
            Long municipalityId,
            Long localityId,
            String postalCode
    ) {
        if (postalCode == null) {
            return;
        }

        validatePostalCodeFormat(postalCode);

        if (!hasPostalRelationship(
                municipalityId,
                localityId,
                postalCode
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    INVALID_POSTAL_RELATIONSHIP_MESSAGE
            );
        }
    }

    private void validatePostalCodeFormat(String postalCode) {
        if (!POSTAL_CODE_PATTERN.matcher(postalCode).matches()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    INVALID_POSTAL_CODE_MESSAGE
            );
        }
    }

    private boolean hasPostalRelationship(
            Long municipalityId,
            Long localityId,
            String postalCode
    ) {
        if (localityId == null) {
            return repository.countPostalCodeByMunicipality(
                    municipalityId,
                    postalCode
            ) > NO_MATCHES;
        }

        return repository.countPostalCodeByLocality(
                municipalityId,
                localityId,
                postalCode
        ) > NO_MATCHES;
    }
}