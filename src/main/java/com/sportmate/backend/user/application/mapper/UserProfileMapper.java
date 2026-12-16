package com.sportmate.backend.user.application.mapper;

import com.sportmate.backend.user.application.dto.UserProfileDto;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import org.springframework.stereotype.Component;

/**
 * Maps the user entity to a response without credentials or session data.
 */
@Component
public class UserProfileMapper {

    public UserProfileDto toDto(UserEntity user) {
        return new UserProfileDto(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getRole(),
                user.getMunicipalityId(),
                user.getLocalityId(),
                user.getPostalCode(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
