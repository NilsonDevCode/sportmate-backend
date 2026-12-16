package com.sportmate.backend.townhall.application.service;

import com.sportmate.backend.geography.application.service.ResidenceValidationService;
import com.sportmate.backend.townhall.application.dto.TownHallDto;
import com.sportmate.backend.townhall.infrastructure.persistence.constant.TownHallSchemaConstant;
import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallEntity;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Internal registration and catalogue operations; not exposed for HTTP writes. */
@Service
public class TownHallRegistrationService {

    private static final boolean READ_ONLY_TRANSACTION = true;
    private static final String DUPLICATE_TOWN_HALL_MESSAGE = "The municipality already has an active town hall";
    private static final String TOWN_HALL_NOT_FOUND_MESSAGE = "Town hall not found";

    private final TownHallRepository repository;
    private final ResidenceValidationService geography;
    private final Clock clock;

    public TownHallRegistrationService(TownHallRepository repository,
            ResidenceValidationService geography, Clock clock) {
        this.repository = repository;
        this.geography = geography;
        this.clock = clock;
    }

    @Transactional
    public TownHallDto register(Long municipalityId) {
        geography.validateResidence(municipalityId, null, null);
        if (repository.existsByMunicipalityIdAndActiveTrue(municipalityId)) {
            throw duplicateTownHall();
        }
        TownHallEntity townHall = persist(new TownHallEntity(municipalityId, clock.instant()));
        return findDetails(townHall.getId());
    }

    @Transactional(readOnly = READ_ONLY_TRANSACTION)
    public List<TownHallDto> listActive() {
        return repository.listActiveDetails();
    }

    @Transactional(readOnly = READ_ONLY_TRANSACTION)
    public List<TownHallDto> listAll() {
        return repository.listAllDetails();
    }

    @Transactional(readOnly = READ_ONLY_TRANSACTION)
    public TownHallDto getDetails(UUID townHallId) {
        return findDetails(townHallId);
    }

    private TownHallDto findDetails(UUID townHallId) {
        return repository.findDetailsById(townHallId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, TOWN_HALL_NOT_FOUND_MESSAGE));
    }

    private TownHallEntity persist(TownHallEntity townHall) {
        try {
            return repository.saveAndFlush(townHall);
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateTownHall(exception)) {
                throw duplicateTownHall();
            }
            throw exception;
        }
    }

    private boolean isDuplicateTownHall(Throwable exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation
                    && TownHallSchemaConstant.UNIQUE_ACTIVE_MUNICIPALITY.equals(violation.getConstraintName())) {
                return Boolean.TRUE;
            }
            cause = cause.getCause();
        }
        return Boolean.FALSE;
    }

    private ResponseStatusException duplicateTownHall() {
        return new ResponseStatusException(HttpStatus.CONFLICT, DUPLICATE_TOWN_HALL_MESSAGE);
    }
}
