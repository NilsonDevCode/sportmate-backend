package com.sportmate.backend.notification.presentation.controller;

import com.sportmate.backend.auth.infrastructure.security.constant.JwtSecurityConstant;
import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.presentation.constant.EventApiConstant;
import com.sportmate.backend.notification.application.dto.NotificationDeviceRequestDto;
import com.sportmate.backend.notification.application.dto.NotificationPageDto;
import com.sportmate.backend.notification.application.dto.NotificationUnreadCountDto;
import com.sportmate.backend.notification.application.service.NotificationDeviceService;
import com.sportmate.backend.notification.application.service.NotificationInboxService;
import com.sportmate.backend.notification.domain.enumeration.NotificationFilterEnum;
import com.sportmate.backend.notification.presentation.constant.NotificationApiConstant;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {

    private final NotificationInboxService inbox;
    private final NotificationDeviceService devices;

    public NotificationController(NotificationInboxService inbox, NotificationDeviceService devices) {
        this.inbox = inbox;
        this.devices = devices;
    }

    @GetMapping(NotificationApiConstant.BASE_PATH)
    public ResponseEntity<NotificationPageDto> list(@AuthenticationPrincipal Jwt principal,
            @RequestParam(name = EventApiConstant.PAGE_PARAM, defaultValue = EventConstant.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = EventApiConstant.SIZE_PARAM, defaultValue = EventConstant.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = NotificationApiConstant.FILTER_PARAM, required = false) NotificationFilterEnum filter) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(inbox.list(actor(principal), page, size, filter));
    }

    @PutMapping(NotificationApiConstant.READ_PATH)
    public ResponseEntity<Void> markRead(@AuthenticationPrincipal Jwt principal,
            @PathVariable(NotificationApiConstant.NOTIFICATION_ID) UUID notificationId) {
        inbox.markRead(actor(principal), notificationId);
        return noContent();
    }

    @GetMapping(NotificationApiConstant.UNREAD_COUNT_PATH)
    public ResponseEntity<NotificationUnreadCountDto> unreadCount(@AuthenticationPrincipal Jwt principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(inbox.unreadCount(actor(principal)));
    }

    @PutMapping(NotificationApiConstant.MARK_ALL_READ_PATH)
    public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal Jwt principal) {
        inbox.markAllRead(actor(principal));
        return noContent();
    }

    @DeleteMapping(NotificationApiConstant.DETAIL_PATH)
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt principal,
            @PathVariable(NotificationApiConstant.NOTIFICATION_ID) UUID notificationId) {
        inbox.delete(actor(principal), notificationId);
        return noContent();
    }

    @DeleteMapping(NotificationApiConstant.DELETE_READ_PATH)
    public ResponseEntity<Void> deleteRead(@AuthenticationPrincipal Jwt principal) {
        inbox.deleteRead(actor(principal));
        return noContent();
    }

    @PutMapping(NotificationApiConstant.DEVICE_PATH)
    public ResponseEntity<Void> bind(@AuthenticationPrincipal Jwt principal, @Valid @RequestBody NotificationDeviceRequestDto request) {
        devices.bind(actor(principal), session(principal), request.installationId());
        return noContent();
    }

    @DeleteMapping(NotificationApiConstant.DEVICE_PATH)
    public ResponseEntity<Void> unbind(@AuthenticationPrincipal Jwt principal) {
        devices.unbind(actor(principal), session(principal));
        return noContent();
    }

    private UUID actor(Jwt principal) {
        return UUID.fromString(principal.getSubject());
    }

    private UUID session(Jwt principal) {
        return UUID.fromString(principal.getClaimAsString(JwtSecurityConstant.SESSION_ID_CLAIM));
    }

    private ResponseEntity<Void> noContent() {
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
