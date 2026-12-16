package com.sportmate.backend.sport.application.service;

import com.sportmate.backend.sport.application.dto.SportDto;
import com.sportmate.backend.sport.application.mapper.SportMapper;
import com.sportmate.backend.sport.infrastructure.persistence.repository.SportRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Provides the fixed catalogue and validates sport references for future event commands. */
@Service
public class SportCatalogueService {

    private static final boolean READ_ONLY_TRANSACTION = true;
    private static final String SPORT_REQUIRED_MESSAGE = "Sport is required";
    private static final String UNKNOWN_SPORT_MESSAGE = "Sport does not exist in the catalogue";

    private final SportRepository repository;
    private final SportMapper mapper;

    public SportCatalogueService(SportRepository repository, SportMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = READ_ONLY_TRANSACTION)
    public List<SportDto> listAll() {
        return repository.findAllByOrderByNameAscIdAsc().stream().map(mapper::toDto).toList();
    }

    @Transactional(readOnly = READ_ONLY_TRANSACTION)
    public SportDto requireExistingSport(Long sportId) {
        if (sportId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, SPORT_REQUIRED_MESSAGE);
        }
        return repository.findById(sportId).map(mapper::toDto).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, UNKNOWN_SPORT_MESSAGE));
    }
}
