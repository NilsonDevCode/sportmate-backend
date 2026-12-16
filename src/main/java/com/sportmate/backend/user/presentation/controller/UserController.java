package com.sportmate.backend.user.presentation.controller;

import com.sportmate.backend.user.application.dto.ChangePasswordRequestDto;
import com.sportmate.backend.user.application.dto.DeleteAccountRequestDto;
import com.sportmate.backend.user.application.dto.UpdateUserProfileRequestDto;
import com.sportmate.backend.user.application.dto.UserProfileDto;
import com.sportmate.backend.user.application.service.UserAccountDeletionService;
import com.sportmate.backend.user.application.service.UserPasswordService;
import com.sportmate.backend.user.application.service.UserProfileService;
import com.sportmate.backend.user.presentation.constant.UserApiConstant;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes self-service account operations for authenticated users. */
@RestController
@RequestMapping(UserApiConstant.BASE_PATH)
public class UserController {

    private final UserProfileService profileService;
    private final UserPasswordService passwordService;
    private final UserAccountDeletionService deletionService;

    public UserController(
            UserProfileService profileService,
            UserPasswordService passwordService,
            UserAccountDeletionService deletionService
    ) {
        this.profileService = profileService;
        this.passwordService = passwordService;
        this.deletionService = deletionService;
    }

    @GetMapping(value = UserApiConstant.ME_PATH,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UserProfileDto> getOwnProfile(@AuthenticationPrincipal Jwt principal) {
        return profileResponse(profileService.getOwnProfile(userId(principal)));
    }

    @PatchMapping(value = UserApiConstant.ME_PATH,
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UserProfileDto> updateOwnProfile(
            @AuthenticationPrincipal Jwt principal,
            @Valid @RequestBody UpdateUserProfileRequestDto request
    ) {
        return profileResponse(profileService.updateOwnProfile(userId(principal), request));
    }

    @PostMapping(value = UserApiConstant.CHANGE_PASSWORD_PATH,
            consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> changeOwnPassword(
            @AuthenticationPrincipal Jwt principal,
            @Valid @RequestBody ChangePasswordRequestDto request
    ) {
        passwordService.changeOwnPassword(userId(principal), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = UserApiConstant.DELETION_PATH,
            consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> deleteOwnAccount(
            @AuthenticationPrincipal Jwt principal,
            @Valid @RequestBody DeleteAccountRequestDto request
    ) {
        deletionService.deleteOwnAccount(userId(principal), request);
        return ResponseEntity.noContent().build();
    }

    private UUID userId(Jwt principal) {
        return UUID.fromString(principal.getSubject());
    }

    private ResponseEntity<UserProfileDto> profileResponse(UserProfileDto profile) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(profile);
    }
}
