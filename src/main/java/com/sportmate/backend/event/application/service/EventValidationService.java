package com.sportmate.backend.event.application.service;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.application.dto.EventRequestDto;
import com.sportmate.backend.sport.application.service.SportCatalogueService;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallRepository;
import jakarta.validation.Validator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventValidationService {

    private final Validator validator;
    private final SportCatalogueService sports;
    private final TownHallRepository geography;
    private final GoogleMapsLinkValidator maps;

    public EventValidationService(Validator validator, SportCatalogueService sports,
            TownHallRepository geography, GoogleMapsLinkValidator maps) {
        this.validator = validator;
        this.sports = sports;
        this.geography = geography;
        this.maps = maps;
    }

    public void validate(EventRequestDto request, Instant now) {
        if (request == null || !validator.validate(request).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EventConstant.INVALID_INPUT);
        }
        if (!request.startsAt().truncatedTo(ChronoUnit.MICROS).isAfter(now)
                || !request.endsAt().truncatedTo(ChronoUnit.MICROS).isAfter(request.startsAt().truncatedTo(ChronoUnit.MICROS))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EventConstant.INVALID_DATE);
        }
        sports.requireExistingSport(request.sportId());
        if (geography.findMunicipalLocality(request.municipalityId(), request.localityId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EventConstant.INVALID_TERRITORY);
        }
        maps.validate(request.mapsUrl());
    }
}
