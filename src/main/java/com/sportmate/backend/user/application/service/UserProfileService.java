package com.sportmate.backend.user.application.service;

import com.sportmate.backend.geography.application.service.ResidenceValidationService;
import com.sportmate.backend.user.application.constant.UserAccountConstant;
import com.sportmate.backend.user.application.dto.UpdateUserProfileRequestDto;
import com.sportmate.backend.user.application.dto.UserProfileDto;
import com.sportmate.backend.user.application.dto.UserResidenceRequestDto;
import com.sportmate.backend.user.application.mapper.UserProfileMapper;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.constant.UserSchemaConstant;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Retrieves and updates the authenticated user's own profile.
 */
@Service
public class UserProfileService {

    private static final boolean READ_ONLY_TRANSACTION = true;

    private static final String PROFILE_UPDATE_FORBIDDEN_MESSAGE =
            "Only citizens can update this profile";
    private static final String EMPTY_PROFILE_UPDATE_MESSAGE =
            "No profile changes were provided";
    private static final String INVALID_FIRST_NAME_MESSAGE =
            "Invalid first name";
    private static final String INVALID_LAST_NAME_MESSAGE =
            "Invalid last name";

    private final UserRepository repository;
    private final ResidenceValidationService residenceValidationService;
    private final UserProfileMapper mapper;
    private final Clock clock;

    public UserProfileService(
            UserRepository repository,
            ResidenceValidationService residenceValidationService,
            UserProfileMapper mapper,
            Clock clock
    ) {
        this.repository = repository;
        this.residenceValidationService = residenceValidationService;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = READ_ONLY_TRANSACTION)
    public UserProfileDto getOwnProfile(UUID userId) {
        UserEntity user = repository.findById(userId)
                .filter(UserEntity::isEnabled)
                .orElseThrow(this::accountUnavailable);

        return mapper.toDto(user);
    }

    @Transactional
    public UserProfileDto updateOwnProfile(
            UUID userId,
            UpdateUserProfileRequestDto request
    ) {
        UserEntity user = repository.findLockedById(userId)
                .filter(UserEntity::isEnabled)
                .orElseThrow(this::accountUnavailable);

        validateUpdate(user, request);
        applyUpdate(user, request);

        return mapper.toDto(user);
    }

    private void validateUpdate(
            UserEntity user,
            UpdateUserProfileRequestDto request
    ) {
        if (user.getRole() != UserRoleEnum.CITIZEN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    PROFILE_UPDATE_FORBIDDEN_MESSAGE
            );
        }

        if (request == null || !request.hasChanges()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    EMPTY_PROFILE_UPDATE_MESSAGE
            );
        }
    }

    private void applyUpdate(
            UserEntity user,
            UpdateUserProfileRequestDto request
    ) {
        String firstName = resolveFirstName(user, request.firstName());
        String lastName = resolveLastName(user, request.lastName());
        UserResidenceRequestDto residence = resolveResidence(user, request.residence());

        user.updateProfile(
                firstName,
                lastName,
                residence.municipalityId(),
                residence.localityId(),
                residence.postalCode(),
                clock.instant()
        );
    }

    private String resolveFirstName(UserEntity user, String firstName) {
        return firstName == null
                ? user.getFirstName()
                : normalizeName(firstName, UserSchemaConstant.FIRST_NAME_LENGTH,
                        INVALID_FIRST_NAME_MESSAGE);
    }

    private String resolveLastName(UserEntity user, String lastName) {
        return lastName == null
                ? user.getLastName()
                : normalizeName(lastName, UserSchemaConstant.LAST_NAME_LENGTH,
                        INVALID_LAST_NAME_MESSAGE);
    }

    private String normalizeName(String name, int maximumLength, String message) {
        String normalizedName = name.strip();

        if (normalizedName.isBlank() || normalizedName.length() > maximumLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }

        return normalizedName;
    }

    private UserResidenceRequestDto resolveResidence(
            UserEntity user,
            UserResidenceRequestDto residence
    ) {
        if (residence == null) {
            return new UserResidenceRequestDto(
                    user.getMunicipalityId(), user.getLocalityId(), user.getPostalCode()
            );
        }

        residenceValidationService.validateResidence(
                residence.municipalityId(), residence.localityId(), residence.postalCode()
        );

        return residence;
    }

    private ResponseStatusException accountUnavailable() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, UserAccountConstant.ACCOUNT_UNAVAILABLE_MESSAGE);
    }
}
