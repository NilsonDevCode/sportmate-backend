package com.sportmate.backend.event.presentation.controller;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.application.dto.EventCancellationRequestDto;
import com.sportmate.backend.event.application.dto.EventBulkDeleteRequestDto;
import com.sportmate.backend.event.application.dto.EventHistoryClearRequestDto;
import com.sportmate.backend.event.application.service.EventHistoryDeletionService;
import com.sportmate.backend.event.domain.enumeration.EventStatusEnum;
import org.springframework.web.bind.annotation.DeleteMapping;
import java.util.List;
import com.sportmate.backend.event.application.dto.EventDto;
import com.sportmate.backend.event.application.dto.EventFilterDto;
import com.sportmate.backend.event.application.dto.EventPageDto;
import com.sportmate.backend.event.application.dto.EventRequestDto;
import com.sportmate.backend.event.application.service.EventCommandService;
import com.sportmate.backend.event.application.service.EventQueryService;
import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import com.sportmate.backend.event.presentation.constant.EventApiConstant;
import com.sportmate.backend.sport.domain.enumeration.SportCategoryEnum;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(EventApiConstant.BASE_PATH)
public class EventController {

    private final EventCommandService commands;
    private final EventQueryService queries;
    private final EventHistoryDeletionService deletion;
    private static final String HISTORY_PATH = "/history";
    private static final String BULK_DELETE_PATH = "/history/bulk-delete";
    private static final String CLEAR_HISTORY_PATH = "/history/clear";
    private static final String STATUS_PARAM = "status";
    private static final String DESCENDING_PARAM = "descending";

    public EventController(EventCommandService commands, EventQueryService queries, EventHistoryDeletionService deletion) {
        this.commands = commands;
        this.queries = queries;
        this.deletion = deletion;
    }

    @PostMapping
    public ResponseEntity<EventDto> create(@AuthenticationPrincipal Jwt principal, @Valid @RequestBody EventRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(commands.create(actor(principal), request));
    }

    @PutMapping(EventApiConstant.DETAIL_PATH)
    public ResponseEntity<EventDto> update(@AuthenticationPrincipal Jwt principal,
            @PathVariable(EventApiConstant.EVENT_ID) UUID eventId, @RequestParam(EventApiConstant.REVISION_PARAM) long revision,
            @Valid @RequestBody EventRequestDto request) {
        return response(commands.update(actor(principal), eventId, revision, request));
    }

    @PostMapping(EventApiConstant.CANCEL_PATH)
    public ResponseEntity<EventDto> cancel(@AuthenticationPrincipal Jwt principal,
            @PathVariable(EventApiConstant.EVENT_ID) UUID eventId, @Valid @RequestBody EventCancellationRequestDto request) {
        return response(commands.cancel(actor(principal), eventId, request));
    }

    @GetMapping
    public ResponseEntity<EventPageDto> list(@AuthenticationPrincipal Jwt principal,
            @RequestParam(name = EventApiConstant.MUNICIPALITY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long municipalityId,
            @RequestParam(name = EventApiConstant.LOCALITY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long localityId,
            @RequestParam(name = EventApiConstant.ORGANIZER_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) EventOrganizerTypeEnum organizerType,
            @RequestParam(name = EventApiConstant.COMMUNITY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long communityId,
            @RequestParam(name = EventApiConstant.PROVINCE_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long provinceId,
            @RequestParam(name = EventApiConstant.POSTAL_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) String postalCode,
            @RequestParam(name = EventApiConstant.SPORT_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long sportId,
            @RequestParam(name = EventApiConstant.CATEGORY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) SportCategoryEnum category,
            @RequestParam(name = EventApiConstant.FROM_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Instant from,
            @RequestParam(name = EventApiConstant.TO_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Instant to,
            @RequestParam(name = EventApiConstant.AVAILABLE_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Boolean availableOnly,
            @RequestParam(name = EventApiConstant.TEXT_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) String text,
            @RequestParam(name = STATUS_PARAM, required = false) EventStatusEnum status,
            @RequestParam(name = DESCENDING_PARAM, required = false) Boolean descending,
            @RequestParam(name = EventApiConstant.PAGE_PARAM, defaultValue = EventConstant.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = EventApiConstant.SIZE_PARAM, defaultValue = EventConstant.DEFAULT_SIZE_TEXT) int size) {
        return response(queries.list(actor(principal), new EventFilterDto(municipalityId, localityId, organizerType, page, size,
                communityId, provinceId, postalCode, sportId, category, from, to, availableOnly, text, status, descending, false)));
    }

    @GetMapping(EventApiConstant.OWN_PATH)
    public ResponseEntity<EventPageDto> mine(@AuthenticationPrincipal Jwt principal,
            @RequestParam(name = EventApiConstant.MUNICIPALITY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long municipalityId,
            @RequestParam(name = EventApiConstant.LOCALITY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long localityId,
            @RequestParam(name = EventApiConstant.ORGANIZER_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) EventOrganizerTypeEnum organizerType,
            @RequestParam(name = EventApiConstant.COMMUNITY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long communityId,
            @RequestParam(name = EventApiConstant.PROVINCE_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long provinceId,
            @RequestParam(name = EventApiConstant.POSTAL_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) String postalCode,
            @RequestParam(name = EventApiConstant.SPORT_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long sportId,
            @RequestParam(name = EventApiConstant.CATEGORY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) SportCategoryEnum category,
            @RequestParam(name = EventApiConstant.FROM_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Instant from,
            @RequestParam(name = EventApiConstant.TO_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Instant to,
            @RequestParam(name = EventApiConstant.AVAILABLE_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Boolean availableOnly,
            @RequestParam(name = EventApiConstant.TEXT_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) String text,
            @RequestParam(name = STATUS_PARAM, required = false) EventStatusEnum status,
            @RequestParam(name = DESCENDING_PARAM, required = false) Boolean descending,
            @RequestParam(name = EventApiConstant.PAGE_PARAM, defaultValue = EventConstant.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = EventApiConstant.SIZE_PARAM, defaultValue = EventConstant.DEFAULT_SIZE_TEXT) int size) {
        return response(queries.listOwn(actor(principal), new EventFilterDto(municipalityId, localityId, organizerType, page, size,
                communityId, provinceId, postalCode, sportId, category, from, to, availableOnly, text, status, descending, false)));
    }

    @GetMapping(HISTORY_PATH)
    public ResponseEntity<EventPageDto> history(@AuthenticationPrincipal Jwt principal,
            @RequestParam(name = EventApiConstant.MUNICIPALITY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long municipalityId,
            @RequestParam(name = EventApiConstant.LOCALITY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long localityId,
            @RequestParam(name = EventApiConstant.ORGANIZER_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) EventOrganizerTypeEnum organizerType,
            @RequestParam(name = EventApiConstant.COMMUNITY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long communityId,
            @RequestParam(name = EventApiConstant.PROVINCE_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long provinceId,
            @RequestParam(name = EventApiConstant.POSTAL_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) String postalCode,
            @RequestParam(name = EventApiConstant.SPORT_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Long sportId,
            @RequestParam(name = EventApiConstant.CATEGORY_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) SportCategoryEnum category,
            @RequestParam(name = EventApiConstant.FROM_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Instant from,
            @RequestParam(name = EventApiConstant.TO_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Instant to,
            @RequestParam(name = EventApiConstant.AVAILABLE_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) Boolean availableOnly,
            @RequestParam(name = EventApiConstant.TEXT_PARAM, required = EventApiConstant.OPTIONAL_PARAMETER) String text,
            @RequestParam(name = STATUS_PARAM, required = false) EventStatusEnum status,
            @RequestParam(name = DESCENDING_PARAM, required = false) Boolean descending,
            @RequestParam(name = EventApiConstant.PAGE_PARAM, defaultValue = EventConstant.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = EventApiConstant.SIZE_PARAM, defaultValue = EventConstant.DEFAULT_SIZE_TEXT) int size) {
        return response(queries.listOwn(actor(principal), new EventFilterDto(municipalityId, localityId, organizerType, page, size,
                communityId, provinceId, postalCode, sportId, category, from, to, availableOnly, text, status, descending, true)));
    }

    @DeleteMapping(EventApiConstant.DETAIL_PATH)
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt principal,
            @PathVariable(EventApiConstant.EVENT_ID) UUID eventId) {
        deletion.delete(actor(principal), List.of(eventId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping(BULK_DELETE_PATH)
    public ResponseEntity<Void> bulkDelete(@AuthenticationPrincipal Jwt principal,
            @Valid @RequestBody EventBulkDeleteRequestDto request) {
        deletion.delete(actor(principal), request.eventIds());
        return ResponseEntity.noContent().build();
    }

    @PostMapping(CLEAR_HISTORY_PATH)
    public ResponseEntity<Void> clearHistory(@AuthenticationPrincipal Jwt principal,
            @Valid @RequestBody EventHistoryClearRequestDto request) {
        deletion.clear(actor(principal), request.scope());
        return ResponseEntity.noContent().build();
    }

    @GetMapping(EventApiConstant.DETAIL_PATH)
    public ResponseEntity<EventDto> detail(@AuthenticationPrincipal Jwt principal, @PathVariable(EventApiConstant.EVENT_ID) UUID eventId) {
        return response(queries.detail(actor(principal), eventId));
    }

    private UUID actor(Jwt principal) {
        return UUID.fromString(principal.getSubject());
    }

    private <T> ResponseEntity<T> response(T dto) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(dto);
    }
}
