package com.sportmate.backend.sport.presentation.controller;

import com.sportmate.backend.sport.application.dto.SportDto;
import com.sportmate.backend.sport.application.service.SportCatalogueService;
import com.sportmate.backend.sport.presentation.constant.SportApiConstant;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes the same read-only catalogue to citizens and municipal staff. */
@RestController
@RequestMapping(SportApiConstant.BASE_PATH)
public class SportController {

    private final SportCatalogueService catalogue;

    public SportController(SportCatalogueService catalogue) {
        this.catalogue = catalogue;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<SportDto> listAll() {
        return catalogue.listAll();
    }
}
