package com.sportmate.backend.townhall.presentation.controller;

import com.sportmate.backend.townhall.application.dto.MunicipalContextDto;
import com.sportmate.backend.townhall.application.service.MunicipalTerritoryService;
import com.sportmate.backend.townhall.presentation.constant.TownHallApiConstant;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes only the authenticated worker's own management context. */
@RestController
@RequestMapping(TownHallApiConstant.BASE_PATH)
public class TownHallController {

    private final MunicipalTerritoryService territory;

    public TownHallController(MunicipalTerritoryService territory) {
        this.territory = territory;
    }

    @GetMapping(value = TownHallApiConstant.ME_PATH, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MunicipalContextDto> getOwnContext(@AuthenticationPrincipal Jwt principal) {
        MunicipalContextDto context = territory.getOwnContext(UUID.fromString(principal.getSubject()));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(context);
    }
}
