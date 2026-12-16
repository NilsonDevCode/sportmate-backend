package com.sportmate.backend.sport.application.mapper;

import com.sportmate.backend.sport.application.dto.SportDto;
import com.sportmate.backend.sport.infrastructure.persistence.entity.SportEntity;
import org.springframework.stereotype.Component;

/** Maps persistence records to the shared client contract. */
@Component
public class SportMapper {

    public SportDto toDto(SportEntity sport) {
        return new SportDto(sport.getId(), sport.getCode(), sport.getName(), sport.getCategory(),
                sport.getCategory().getDisplayName());
    }
}
