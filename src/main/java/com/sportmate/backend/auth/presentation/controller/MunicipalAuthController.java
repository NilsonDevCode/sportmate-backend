package com.sportmate.backend.auth.presentation.controller;

import com.sportmate.backend.auth.application.dto.AuthTokenResponseDto;
import com.sportmate.backend.auth.application.dto.LoginRequestDto;
import com.sportmate.backend.auth.application.dto.MunicipalChallengeDto;
import com.sportmate.backend.auth.application.dto.MunicipalChallengeRequestDto;
import com.sportmate.backend.auth.application.dto.MunicipalEnrollmentDto;
import com.sportmate.backend.auth.application.dto.MunicipalPasswordRequestDto;
import com.sportmate.backend.auth.application.dto.MunicipalTotpRequestDto;
import com.sportmate.backend.auth.application.service.MunicipalAuthService;
import com.sportmate.backend.auth.presentation.constant.MunicipalAuthApiConstant;
import com.sportmate.backend.shared.presentation.constant.ApiHttpConstant;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes municipal setup and MFA without granting ordinary API access before verification. */
@RestController
@RequestMapping(value = MunicipalAuthApiConstant.BASE_PATH,
        consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
public class MunicipalAuthController {

    private final MunicipalAuthService service;

    public MunicipalAuthController(MunicipalAuthService service) {
        this.service = service;
    }

    @PostMapping(MunicipalAuthApiConstant.LOGIN_PATH)
    public ResponseEntity<MunicipalChallengeDto> login(@Valid @RequestBody LoginRequestDto request) {
        return sensitiveResponse(service.login(request));
    }

    @PostMapping(MunicipalAuthApiConstant.PASSWORD_PATH)
    public ResponseEntity<MunicipalChallengeDto> changePassword(
            @Valid @RequestBody MunicipalPasswordRequestDto request) {
        return sensitiveResponse(service.changeInitialPassword(request));
    }

    @PostMapping(MunicipalAuthApiConstant.ENROLL_PATH)
    public ResponseEntity<MunicipalEnrollmentDto> enroll(@Valid @RequestBody MunicipalChallengeRequestDto request) {
        return sensitiveResponse(service.enroll(request.challengeToken()));
    }

    @PostMapping(MunicipalAuthApiConstant.VERIFY_PATH)
    public ResponseEntity<AuthTokenResponseDto> verify(@Valid @RequestBody MunicipalTotpRequestDto request) {
        return sensitiveResponse(service.verify(request));
    }

    private <T> ResponseEntity<T> sensitiveResponse(T response) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, ApiHttpConstant.NO_CACHE).body(response);
    }
}
