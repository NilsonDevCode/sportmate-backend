package com.sportmate.backend.auth.presentation.controller;

import com.sportmate.backend.auth.application.dto.AuthTokenResponseDto;
import com.sportmate.backend.auth.application.dto.LoginRequestDto;
import com.sportmate.backend.auth.application.dto.RefreshTokenRequestDto;
import com.sportmate.backend.auth.application.dto.RegisterRequestDto;
import com.sportmate.backend.auth.application.service.AuthSessionService;
import com.sportmate.backend.auth.presentation.constant.AuthApiConstant;
import com.sportmate.backend.shared.presentation.constant.ApiHttpConstant;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes the authentication session API. */
@RestController
@RequestMapping(AuthApiConstant.BASE_PATH)
public class AuthController {

    private final AuthSessionService sessionService;

    public AuthController(AuthSessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping(value = AuthApiConstant.REGISTER_PATH,
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AuthTokenResponseDto> register(
            @Valid @RequestBody RegisterRequestDto request
    ) {
        return tokenResponse(HttpStatus.CREATED, sessionService.register(request));
    }

    @PostMapping(value = AuthApiConstant.LOGIN_PATH,
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AuthTokenResponseDto> login(
            @Valid @RequestBody LoginRequestDto request
    ) {
        return tokenResponse(HttpStatus.OK, sessionService.login(request));
    }

    @PostMapping(value = AuthApiConstant.REFRESH_PATH,
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AuthTokenResponseDto> refresh(
            @Valid @RequestBody RefreshTokenRequestDto request
    ) {
        return tokenResponse(HttpStatus.OK, sessionService.refresh(request.refreshToken()));
    }

    @PostMapping(value = AuthApiConstant.LOGOUT_PATH,
            consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequestDto request) {
        sessionService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping(AuthApiConstant.LOGOUT_ALL_PATH)
    public ResponseEntity<Void> logoutAll(@AuthenticationPrincipal Jwt principal) {
        sessionService.logoutAll(UUID.fromString(principal.getSubject()));
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<AuthTokenResponseDto> tokenResponse(
            HttpStatus status, AuthTokenResponseDto response
    ) {
        return ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, ApiHttpConstant.NO_CACHE)
                .body(response);
    }
}
