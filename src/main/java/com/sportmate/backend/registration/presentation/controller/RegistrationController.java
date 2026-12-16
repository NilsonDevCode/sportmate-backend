package com.sportmate.backend.registration.presentation.controller;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.presentation.constant.EventApiConstant;
import com.sportmate.backend.registration.application.dto.ParticipantDto;
import com.sportmate.backend.registration.application.dto.RegistrationDto;
import com.sportmate.backend.registration.application.dto.RegistrationPageDto;
import com.sportmate.backend.registration.application.service.RegistrationCommandService;
import com.sportmate.backend.registration.application.service.RegistrationQueryService;
import com.sportmate.backend.registration.presentation.constant.RegistrationApiConstant;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RegistrationController {

    private final RegistrationCommandService commands;
    private final RegistrationQueryService queries;

    public RegistrationController(RegistrationCommandService commands, RegistrationQueryService queries) {
        this.commands = commands;
        this.queries = queries;
    }

    @PostMapping(RegistrationApiConstant.REGISTRATION_ENDPOINT)
    public ResponseEntity<RegistrationDto> register(@AuthenticationPrincipal Jwt principal,
            @PathVariable(EventApiConstant.EVENT_ID) UUID eventId) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(commands.register(actor(principal), eventId));
    }

    @PostMapping(RegistrationApiConstant.RECONFIRM_ENDPOINT)
    public ResponseEntity<RegistrationDto> reconfirm(@AuthenticationPrincipal Jwt principal,
            @PathVariable(EventApiConstant.EVENT_ID) UUID eventId, @RequestParam(EventApiConstant.REVISION_PARAM) long revision) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(commands.reconfirm(actor(principal), eventId, revision));
    }

    @DeleteMapping(RegistrationApiConstant.OWN_REGISTRATION_ENDPOINT)
    public ResponseEntity<Void> cancel(@AuthenticationPrincipal Jwt principal, @PathVariable(EventApiConstant.EVENT_ID) UUID eventId) {
        commands.cancel(actor(principal), eventId);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @GetMapping(RegistrationApiConstant.PARTICIPANTS_ENDPOINT)
    public ResponseEntity<RegistrationPageDto<ParticipantDto>> participants(@AuthenticationPrincipal Jwt principal,
            @PathVariable(EventApiConstant.EVENT_ID) UUID eventId,
            @RequestParam(name = EventApiConstant.PAGE_PARAM, defaultValue = EventConstant.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = EventApiConstant.SIZE_PARAM, defaultValue = EventConstant.DEFAULT_SIZE_TEXT) int size) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(queries.participants(actor(principal), eventId, page, size));
    }

    @GetMapping(RegistrationApiConstant.OWN_LIST_ENDPOINT)
    public ResponseEntity<RegistrationPageDto<RegistrationDto>> own(@AuthenticationPrincipal Jwt principal,
            @RequestParam(name = EventApiConstant.PAGE_PARAM, defaultValue = EventConstant.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = EventApiConstant.SIZE_PARAM, defaultValue = EventConstant.DEFAULT_SIZE_TEXT) int size) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(queries.own(actor(principal), page, size));
    }

    private UUID actor(Jwt principal) {
        return UUID.fromString(principal.getSubject());
    }
}
