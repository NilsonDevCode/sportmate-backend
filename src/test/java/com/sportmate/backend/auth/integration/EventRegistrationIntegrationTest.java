package com.sportmate.backend.auth.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import com.sportmate.backend.event.application.dto.EventCancellationRequestDto;
import com.sportmate.backend.event.application.dto.EventDto;
import com.sportmate.backend.event.application.dto.EventFilterDto;
import com.sportmate.backend.event.application.dto.EventRequestDto;
import com.sportmate.backend.event.application.service.EventCommandService;
import com.sportmate.backend.event.application.service.EventQueryService;
import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import com.sportmate.backend.event.domain.enumeration.EventStatusEnum;
import com.sportmate.backend.notification.application.dto.NotificationDto;
import com.sportmate.backend.notification.application.dto.NotificationPageDto;
import com.sportmate.backend.notification.application.service.NotificationInboxService;
import com.sportmate.backend.notification.application.service.PushDeliveryService;
import com.sportmate.backend.notification.domain.enumeration.NotificationFilterEnum;
import com.sportmate.backend.notification.domain.enumeration.NotificationTypeEnum;
import com.sportmate.backend.notification.domain.model.PushClaim;
import com.sportmate.backend.notification.infrastructure.persistence.repository.PushRepository;
import com.sportmate.backend.notification.presentation.constant.NotificationApiConstant;
import com.sportmate.backend.registration.application.dto.ParticipantDetailsDto;
import com.sportmate.backend.registration.application.dto.RegistrationDto;
import com.sportmate.backend.registration.application.service.ParticipantExpulsionService;
import com.sportmate.backend.registration.application.service.RegistrationCommandService;
import com.sportmate.backend.registration.application.service.RegistrationQueryService;
import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import com.sportmate.backend.registration.infrastructure.persistence.repository.ReconfirmationExpiryRepository;
import com.sportmate.backend.registration.presentation.constant.RegistrationApiConstant;
import com.sportmate.backend.sport.domain.enumeration.SportCategoryEnum;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffRequestDto;
import com.sportmate.backend.townhall.application.dto.TownHallDto;
import com.sportmate.backend.townhall.application.service.MunicipalStaffAdministrationService;
import com.sportmate.backend.townhall.application.service.TownHallRegistrationService;
import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class EventRegistrationIntegrationTest extends AuthIntegrationSupport {

    private static final String EVENTS_PATH = "/api/v1/events";
    private static final String MAPS_URL = "https://maps.app.goo.gl/example";
    private static final String SPOOFED_URL = "https://maps.app.goo.gl.invalid.example/fake";
    private static final String TITLE = "Partido amistoso";
    private static final String DESCRIPTION = "Actividad para participantes principiantes";
    private static final String REASON = "Aviso meteorologico";
    private static final String EMAIL_PATTERN = "event-%s@example.test";
    private static final String FIXTURE_HASH = "fixture-not-used-for-login";
    private static final long ELCHE = 3065L;
    private static final long ALTET = 3065000400L;
    private static final long CARRUS = 3065000800L;
    private static final long ALICANTE = 3014L;
    private static final long ALICANTE_LOCALITY = 3014000200L;
    private static final long FOOTBALL = 1L;
    private static final long UNKNOWN_SPORT = 99999L;
    private static final long INITIAL_REVISION = 0L;
    private static final long UPDATED_REVISION = 1L;
    private static final int ZERO = 0;
    private static final int ONE = 1;
    private static final int TWO = 2;
    private static final int THREE = 3;
    private static final int TEN = 10;
    private static final int HUNDRED = 100;
    private static final int PAGE = 0;
    private static final int SIZE = 50;
    private static final int TIMEOUT = 60;
    private static final int WORKERS = 10;
    private static final long FUTURE_DAYS = 5L;
    private static final long CHANGE_HOURS = 4L;
    private static final String EVENT_BODY = """
            {"sportId":%d,"municipalityId":%d,"localityId":%d,"title":"%s","description":"%s",
             "mapsUrl":"%s","capacity":%d,"startsAt":"%s","endsAt":"%s"}
            """;

    private static final String NOTIFICATIONS_PATH = "/api/v1/notifications";
    private static final String NOTIFICATION_READ_PATH = NOTIFICATIONS_PATH + "/{notificationId}/read";
    private static final String DEVICE_PATH = NOTIFICATIONS_PATH + "/device";
    private static final String RECONFIRM_PATH = EVENTS_PATH + "/{eventId}/registrations/me/reconfirmation";
    private static final String REVISION_PARAMETER = "revision";
    private static final String INSTALLATION_ID = "cExampleInstallation123";
    private static final String DEVICE_BODY = "{\"installationId\":\"%s\"}";
    private static final String ROLLBACK_MESSAGE = "Force transaction rollback";
    private static final String TOTAL_ELEMENTS_JSON = "$.totalElements";
    private static final String TEXT_PARAM = "text";
    private static final String SPORT_PARAM = "sportId";
    private static final String AVAILABLE_PARAM = "availableOnly";
    private static final String TRUE_TEXT = "true";
    private static final String TEXT_QUERY = "futbol";
    private static final String ACCENTED_TITLE = "FÚTBOL amistoso";
    private static final String WILDCARD_QUERY = "%";
    private static final String INVALID_POSTAL = "not-a-code";
    private static final String ALTET_POSTAL = "03195";
    private static final long VALENCIAN_COMMUNITY = 10L;
    private static final long ALICANTE_PROVINCE = 3L;
    private static final long OTHER_PROVINCE = 28L;
    private static final long LEASE_EXPIRY_SECONDS = 301L;
    private static final long RETRY_EXPIRY_SECONDS = 301L;
    private static final long SECOND_REVISION = 2L;
    private static final long ONE_RESULT = 1L;
    private static final long NO_RESULTS = 0L;

    private static final String AUDIT_COUNT = "SELECT count(*) FROM participant_expulsions WHERE registration_id = ?";
    private static final String AUDIT_ACTOR = "SELECT actor_user_id FROM participant_expulsions WHERE registration_id = ?";
    private static final String AUDIT_PREVIOUS_STATUS = "SELECT previous_status FROM participant_expulsions WHERE registration_id = ?";
    private static final String UNREAD_COUNT_JSON = "$.unreadCount";
    private static final String FIRST_TYPE_JSON = "$.content[0].type";
    private static final String ITEMS_JSON = "$.items[0]";
    private static final String MUNICIPALITY_JSON = ITEMS_JSON + ".municipalityName";
    private static final String EMAIL_JSON = ITEMS_JSON + ".email";
    private static final String INVALID_FILTER = "INVALID";

    private final ParticipantExpulsionService expulsions;
    private final NotificationInboxService inbox;
    private final PushRepository push;
    private final ReconfirmationExpiryRepository expiry;
    private final EventCommandService events;
    private final EventQueryService queries;
    private final RegistrationCommandService registrations;
    private final RegistrationQueryService registrationQueries;
    private final UserRepository users;
    private final TownHallRegistrationService halls;
    private final MunicipalStaffAdministrationService staff;
    private final TransactionTemplate transactions;
    private final PasswordEncoder passwords;
    private final Clock clock;

    @Autowired
    EventRegistrationIntegrationTest(WebApplicationContext context, JdbcTemplate jdbcTemplate,
            EventCommandService events, EventQueryService queries, RegistrationCommandService registrations,
            RegistrationQueryService registrationQueries, UserRepository users, TownHallRegistrationService halls,
            MunicipalStaffAdministrationService staff, TransactionTemplate transactions, PasswordEncoder passwords, Clock clock,
            NotificationInboxService inbox, PushRepository push, ReconfirmationExpiryRepository expiry,
            ParticipantExpulsionService expulsions) {
        super(context, jdbcTemplate);
        this.events = events;
        this.queries = queries;
        this.registrations = registrations;
        this.registrationQueries = registrationQueries;
        this.users = users;
        this.halls = halls;
        this.staff = staff;
        this.transactions = transactions;
        this.passwords = passwords;
        this.clock = clock;
        this.inbox = inbox;
        this.expulsions = expulsions;
        this.push = push;
        this.expiry = expiry;
    }

    @org.springframework.beans.factory.annotation.Autowired
    private com.sportmate.backend.event.application.service.EventHistoryDeletionService historyDeletion;

    @Test
    void f18RejectsEndBeforeStart() {
        UUID owner = citizen();
        Instant start = future();
        EventRequestDto input = new EventRequestDto(FOOTBALL, ELCHE, ALTET, TITLE, DESCRIPTION, MAPS_URL,
                TWO, start, start, null);
        expect(HttpStatus.BAD_REQUEST, () -> events.create(owner, input));
    }

    @Test
    void f18CancelledHistoryDeletionPreservesNotificationAndAudit() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        events.cancel(owner, event.id(), new com.sportmate.backend.event.application.dto.EventCancellationRequestDto(REASON));
        assertTrue(!notification(participant).navigable());
        historyDeletion.delete(owner, List.of(event.id()));
        expect(HttpStatus.NOT_FOUND, () -> queries.detail(owner, event.id()));
        assertTrue(!notification(participant).navigable());
        assertEquals(1L, jdbcTemplate.queryForObject("SELECT count(*) FROM event_deletion_audit WHERE event_id = ?", Long.class, event.id()));
    }

    @Test
    void f18BulkDeletionRollsBackWhenSelectionIncludesPublishedEvent() {
        UUID owner = citizen();
        EventDto cancelled = create(owner, TWO);
        EventDto published = create(owner, TWO);
        events.cancel(owner, cancelled.id(), new com.sportmate.backend.event.application.dto.EventCancellationRequestDto(REASON));
        expect(HttpStatus.CONFLICT, () -> historyDeletion.delete(owner, List.of(cancelled.id(), published.id())));
        assertEquals(EventStatusEnum.CANCELLED, queries.detail(owner, cancelled.id()).status());
    }

    @Test
    void f18TemporalTransitionAndHistoryFilter() {
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        jdbcTemplate.update("UPDATE events SET starts_at = CURRENT_TIMESTAMP - INTERVAL '1 hour', ends_at = CURRENT_TIMESTAMP + INTERVAL '1 hour' WHERE id = ?", event.id());
        assertEquals(EventStatusEnum.IN_PROGRESS, queries.detail(owner, event.id()).status());
        expect(HttpStatus.CONFLICT, () -> historyDeletion.delete(owner, List.of(event.id())));
        jdbcTemplate.update("UPDATE events SET ends_at = CURRENT_TIMESTAMP - INTERVAL '1 minute' WHERE id = ?", event.id());
        var filter = new EventFilterDto(null, null, null, PAGE, SIZE, null, null, null, null, null,
                null, null, null, null, EventStatusEnum.COMPLETED, true, true);
        assertEquals(List.of(event.id()), queries.listOwn(owner, filter).events().stream().map(EventDto::id).toList());
        historyDeletion.delete(owner, List.of(event.id()));
    }

    @Autowired
    private com.sportmate.backend.event.application.service.EventTemporalMaintenanceService temporalMaintenance;

    private static final String FINISH_EVENT = "UPDATE events SET starts_at = CURRENT_TIMESTAMP - INTERVAL '2 hours', ends_at = CURRENT_TIMESTAMP - INTERVAL '1 hour' WHERE id = ?";
    private static final String EVENT_STATE = "SELECT status FROM events WHERE id = ?";
    private static final String DELETION_AUDIT_COUNT = "SELECT count(*) FROM event_deletion_audit WHERE event_id = ?";

    @Test
    void f18MaintenancePersistsTransitionsWithoutReadsAndIsIdempotent() {
        UUID owner = citizen();
        EventDto finished = create(owner, TWO);
        EventDto cancelled = create(owner, TWO);
        EventDto ongoing = create(owner, TWO);
        events.cancel(owner, cancelled.id(), new EventCancellationRequestDto(REASON));
        jdbcTemplate.update(FINISH_EVENT, finished.id());
        jdbcTemplate.update(FINISH_EVENT, cancelled.id());
        jdbcTemplate.update("UPDATE events SET starts_at = CURRENT_TIMESTAMP - INTERVAL '1 hour', ends_at = CURRENT_TIMESTAMP + INTERVAL '1 hour' WHERE id = ?", ongoing.id());
        temporalMaintenance.refreshDue();
        temporalMaintenance.refreshDue();
        assertEquals("COMPLETED", jdbcTemplate.queryForObject(EVENT_STATE, String.class, finished.id()));
        assertEquals("CANCELLED", jdbcTemplate.queryForObject(EVENT_STATE, String.class, cancelled.id()));
        assertEquals("IN_PROGRESS", jdbcTemplate.queryForObject(EVENT_STATE, String.class, ongoing.id()));
    }

    @Test
    void f18ClearByScopePreservesOtherOwnersAndActiveEvents() {
        UUID owner = citizen();
        UUID other = citizen();
        EventDto finished = create(owner, TWO);
        EventDto cancelled = create(owner, TWO);
        EventDto active = create(owner, TWO);
        EventDto foreign = create(other, TWO);
        jdbcTemplate.update(FINISH_EVENT, finished.id());
        jdbcTemplate.update(FINISH_EVENT, foreign.id());
        events.cancel(owner, cancelled.id(), new EventCancellationRequestDto(REASON));
        expect(HttpStatus.FORBIDDEN, () -> historyDeletion.delete(owner, List.of(foreign.id())));
        historyDeletion.clear(owner, com.sportmate.backend.event.domain.enumeration.EventHistoryScopeEnum.COMPLETED);
        expect(HttpStatus.NOT_FOUND, () -> queries.detail(owner, finished.id()));
        assertEquals(EventStatusEnum.CANCELLED, queries.detail(owner, cancelled.id()).status());
        historyDeletion.clear(owner, com.sportmate.backend.event.domain.enumeration.EventHistoryScopeEnum.CANCELLED);
        historyDeletion.clear(owner, com.sportmate.backend.event.domain.enumeration.EventHistoryScopeEnum.ALL);
        expect(HttpStatus.NOT_FOUND, () -> queries.detail(owner, cancelled.id()));
        assertEquals(EventStatusEnum.PUBLISHED, queries.detail(owner, active.id()).status());
        assertEquals(EventStatusEnum.COMPLETED, queries.detail(other, foreign.id()).status());
        assertEquals(0L, jdbcTemplate.queryForObject("SELECT count(*) FROM event_registrations WHERE event_id = ?", Long.class, finished.id()));
        assertEquals(1L, jdbcTemplate.queryForObject(DELETION_AUDIT_COUNT, Long.class, finished.id()));
    }

    @Test
    void f18MunicipalClearCannotEscapeAssignedLocality() {
        TownHallDto hall = halls.register(ELCHE);
        UUID general = municipal(hall, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        UUID local = municipal(hall, MunicipalManagementScopeEnum.LOCALITY, ALTET);
        EventDto altet = create(general, TWO);
        EventDto carrus = events.create(general, request(ELCHE, CARRUS, TWO, future()));
        jdbcTemplate.update(FINISH_EVENT, altet.id());
        jdbcTemplate.update(FINISH_EVENT, carrus.id());
        expect(HttpStatus.FORBIDDEN, () -> historyDeletion.delete(local, List.of(carrus.id())));
        historyDeletion.clear(local, com.sportmate.backend.event.domain.enumeration.EventHistoryScopeEnum.ALL);
        expect(HttpStatus.NOT_FOUND, () -> queries.detail(general, altet.id()));
        assertEquals(EventStatusEnum.COMPLETED, queries.detail(general, carrus.id()).status());
        historyDeletion.clear(general, com.sportmate.backend.event.domain.enumeration.EventHistoryScopeEnum.ALL);
        expect(HttpStatus.NOT_FOUND, () -> queries.detail(general, carrus.id()));
    }

    @Test
    void f18ConcurrentClearAuditsEachEventOnce() throws Exception {
        UUID owner = citizen();
        EventDto finished = create(owner, TWO);
        jdbcTemplate.update(FINISH_EVENT, finished.id());
        var scope = com.sportmate.backend.event.domain.enumeration.EventHistoryScopeEnum.ALL;
        assertEquals(TWO, concurrent(List.of(
                () -> { historyDeletion.clear(owner, scope); return true; },
                () -> { historyDeletion.clear(owner, scope); return true; })));
        assertEquals(1L, jdbcTemplate.queryForObject(DELETION_AUDIT_COUNT, Long.class, finished.id()));
    }

    @Test
    void f18HistoryPaginationCountsOnlyMatchingStates() {
        UUID owner = citizen();
        EventDto first = create(owner, TWO);
        EventDto second = create(owner, TWO);
        create(owner, TWO);
        jdbcTemplate.update(FINISH_EVENT, first.id());
        jdbcTemplate.update(FINISH_EVENT, second.id());
        var filter = new EventFilterDto(null, null, null, PAGE, ONE, null, null, null, null, null,
                null, null, null, null, EventStatusEnum.COMPLETED, null, true);
        var result = queries.listOwn(owner, filter);
        assertEquals(TWO, result.totalElements());
        assertEquals(TWO, result.totalPages());
        assertEquals(ONE, result.events().size());
        assertEquals(ONE, queries.listOwn(owner, PAGE, SIZE).totalElements());
    }

    @Test
    void citizenCreationAutomaticallyOccupiesOnePlace() {
        UUID owner = citizen();
        EventDto event = create(owner, THREE);
        assertEquals(EventOrganizerTypeEnum.PRIVATE, event.organizerType());
        assertEquals(owner, event.organizerUserId());
        assertNull(event.townHallId());
        assertEquals(ONE, event.occupiedPlaces());
        assertEquals(TWO, event.availablePlaces());
        assertEquals(ONE, registrationQueries.own(owner, PAGE, SIZE).totalElements());
    }

    @Test
    void rejectsUnknownSport() {
        UUID owner = citizen();
        EventRequestDto input = new EventRequestDto(UNKNOWN_SPORT, ELCHE, ALTET, TITLE, DESCRIPTION, MAPS_URL, TWO, future(), future().plus(ONE, ChronoUnit.HOURS), null);
        expect(HttpStatus.BAD_REQUEST, () -> events.create(owner, input));
    }

    @Test
    void rejectsForeignLocality() {
        UUID owner = citizen();
        expect(HttpStatus.BAD_REQUEST, () -> events.create(owner, request(ELCHE, ALICANTE_LOCALITY, TWO, future())));
    }

    @Test
    void rejectsSpoofedMapsHost() {
        UUID owner = citizen();
        EventRequestDto input = new EventRequestDto(FOOTBALL, ELCHE, ALTET, TITLE, DESCRIPTION, SPOOFED_URL, TWO, future(), future().plus(ONE, ChronoUnit.HOURS), null);
        expect(HttpStatus.BAD_REQUEST, () -> events.create(owner, input));
    }

    @Test
    void rejectsPastEvent() {
        UUID owner = citizen();
        Instant past = clock.instant().minus(FUTURE_DAYS, ChronoUnit.DAYS);
        expect(HttpStatus.BAD_REQUEST, () -> events.create(owner, request(ELCHE, ALTET, TWO, past)));
    }

    @Test
    void permitsChangingDateAndTimeBeforeOtherParticipantsJoin() {
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        Instant changed = event.startsAt().plus(CHANGE_HOURS, ChronoUnit.HOURS);
        EventDto updated = events.update(owner, event.id(), event.revision(), request(ELCHE, ALTET, THREE, changed));
        assertEquals(changed, updated.startsAt());
        assertEquals(THREE, updated.capacity());
        assertEquals(UPDATED_REVISION, updated.revision());
    }

    @Test
    void rejectsStaleRevision() {
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        events.update(owner, event.id(), INITIAL_REVISION, request(ELCHE, ALTET, THREE, event.startsAt()));
        expect(HttpStatus.CONFLICT, () -> events.update(owner, event.id(), INITIAL_REVISION,
                request(ELCHE, ALTET, TWO, event.startsAt())));
    }

    @Test
    void significantChangesWithParticipantsRequireReason() {
        UUID owner = citizen();
        EventDto event = create(owner, THREE);
        registrations.register(citizen(), event.id());
        expect(HttpStatus.BAD_REQUEST, () -> events.update(owner, event.id(), event.revision(),
                request(ELCHE, ALTET, THREE, event.startsAt().plus(CHANGE_HOURS, ChronoUnit.HOURS))));
    }

    @Test
    void capacityCanIncreaseButCannotDropBelowOccupancy() {
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(citizen(), event.id());
        expect(HttpStatus.CONFLICT, () -> events.update(owner, event.id(), event.revision(),
                request(ELCHE, ALTET, ONE, event.startsAt())));
        assertEquals(ONE, events.update(owner, event.id(), event.revision(),
                request(ELCHE, ALTET, THREE, event.startsAt())).availablePlaces());
    }

    @Test
    void nonOwnerCannotEditOrListParticipants() {
        EventDto event = create(citizen(), TWO);
        UUID stranger = citizen();
        expect(HttpStatus.FORBIDDEN, () -> events.update(stranger, event.id(), event.revision(),
                request(ELCHE, ALTET, THREE, event.startsAt())));
        expect(HttpStatus.FORBIDDEN, () -> registrationQueries.participants(stranger, event.id(), PAGE, SIZE));
    }

    @Test
    void registrationCannotBeDuplicatedOrExceedCapacity() {
        EventDto event = create(citizen(), TWO);
        UUID participant = citizen();
        registrations.register(participant, event.id());
        expect(HttpStatus.CONFLICT, () -> registrations.register(participant, event.id()));
        UUID other = citizen();
        expect(HttpStatus.CONFLICT, () -> registrations.register(other, event.id()));
    }

    @Test
    void cancellationReleasesPlaceAndReusesRegistrationIdentity() {
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        UUID participant = citizen();
        RegistrationDto first = registrations.register(participant, event.id());
        registrations.cancel(participant, event.id());
        assertEquals(ONE, queries.detail(owner, event.id()).availablePlaces());
        RegistrationDto second = registrations.register(participant, event.id());
        assertEquals(first.id(), second.id());
        assertEquals(RegistrationStatusEnum.CONFIRMED, second.status());
    }

    @Test
    void organizerCannotLeaveOwnPublishedEvent() {
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        expect(HttpStatus.CONFLICT, () -> registrations.cancel(owner, event.id()));
    }

    @Test
    void cancellationPreventsRegistrationAndCancelsExistingParticipants() {
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        UUID participant = citizen();
        registrations.register(participant, event.id());
        EventDto cancelled = events.cancel(owner, event.id(), new EventCancellationRequestDto(REASON));
        assertEquals(EventStatusEnum.CANCELLED, cancelled.status());
        assertEquals((long) ZERO, cancelled.availablePlaces());
        assertEquals(RegistrationStatusEnum.CANCELLED, registrationQueries.own(participant, PAGE, SIZE).items().getFirst().status());
        UUID other = citizen();
        expect(HttpStatus.CONFLICT, () -> registrations.register(other, event.id()));
    }

    @Test
    void localAdministratorCreatesWithoutOccupyingPlaceAndCannotManageOtherLocality() {
        TownHallDto hall = halls.register(ELCHE);
        UUID local = municipal(hall, MunicipalManagementScopeEnum.LOCALITY, ALTET);
        EventDto event = create(local, TWO);
        assertEquals(EventOrganizerTypeEnum.MUNICIPAL, event.organizerType());
        assertEquals(hall.id(), event.townHallId());
        assertNull(event.organizerUserId());
        assertEquals(TWO, event.availablePlaces());
        expect(HttpStatus.FORBIDDEN, () -> events.create(local, request(ELCHE, CARRUS, TWO, future())));
        expect(HttpStatus.FORBIDDEN, () -> registrations.register(local, event.id()));
    }

    @Test
    void municipalListAndDetailAreRestrictedToAssignedTerritory() {
        TownHallDto hall = halls.register(ELCHE);
        UUID general = municipal(hall, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        UUID local = municipal(hall, MunicipalManagementScopeEnum.LOCALITY, ALTET);
        EventDto altet = create(general, TWO);
        EventDto carrus = events.create(general, request(ELCHE, CARRUS, TWO, future()));
        create(citizen(), TWO);
        assertEquals(TWO, queries.list(general, filter(null)).totalElements());
        assertEquals(List.of(altet.id()), queries.list(local, filter(null)).events().stream().map(EventDto::id).toList());
        expect(HttpStatus.FORBIDDEN, () -> queries.detail(local, carrus.id()));
        expect(HttpStatus.FORBIDDEN, () -> queries.list(local, filter(CARRUS)));
        expect(HttpStatus.FORBIDDEN, () -> events.update(local, carrus.id(), carrus.revision(),
                request(ELCHE, CARRUS, THREE, carrus.startsAt())));
        assertEquals(List.of(carrus.id()), queries.list(general, filter(CARRUS)).events().stream().map(EventDto::id).toList());
    }

    @Test
    void municipalAdministratorCannotManageAnotherHall() {
        TownHallDto hall = halls.register(ELCHE);
        TownHallDto other = halls.register(ALICANTE);
        UUID general = municipal(hall, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        UUID stranger = municipal(other, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        EventDto event = create(general, TWO);
        expect(HttpStatus.FORBIDDEN, () -> events.cancel(stranger, event.id(), new EventCancellationRequestDto(REASON)));
        expect(HttpStatus.FORBIDDEN, () -> registrationQueries.participants(stranger, event.id(), PAGE, SIZE));
    }

    @Test
    void removingMunicipalWorkerDoesNotRemoveInstitutionEvent() {
        TownHallDto hall = halls.register(ELCHE);
        UUID worker = municipal(hall, MunicipalManagementScopeEnum.LOCALITY, ALTET);
        UUID general = municipal(hall, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        EventDto event = create(worker, TWO);
        staff.delete(hall.id(), worker);
        assertEquals(event.id(), queries.detail(general, event.id()).id());
        assertEquals(EventStatusEnum.PUBLISHED, queries.detail(general, event.id()).status());
    }

    @Test
    void retiringTownHallCancelsItsFutureEvents() {
        TownHallDto hall = halls.register(ELCHE);
        UUID worker = municipal(hall, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        EventDto event = create(worker, TWO);
        UUID participant = citizen();
        registrations.register(participant, event.id());
        staff.retireTownHall(hall.id());
        assertEquals(EventStatusEnum.CANCELLED, queries.detail(participant, event.id()).status());
        assertEquals(RegistrationStatusEnum.CANCELLED, registrationQueries.own(participant, PAGE, SIZE).items().getFirst().status());
        assertEquals(NotificationTypeEnum.EVENT_CANCELLED, notification(participant).type());
    }

    @Test
    void deletingCitizenAnonymizesOwnedEventsAndReleasesOtherPlaces() throws Exception {
        Session owner = register(AuthFixtureConstant.EMAIL);
        UUID ownerId = userId(owner);
        UUID other = citizen();
        EventDto owned = create(ownerId, TWO);
        EventDto joined = create(other, TWO);
        registrations.register(ownerId, joined.id());
        registrations.register(other, owned.id());
        deleteAccount(owner.accessToken(), AuthFixtureConstant.PASSWORD).andExpect(status().isNoContent());
        EventDto cancelled = queries.detail(other, owned.id());
        assertEquals(EventStatusEnum.CANCELLED, cancelled.status());
        assertNull(cancelled.organizerUserId());
        assertEquals(NotificationTypeEnum.EVENT_CANCELLED, notification(other).type());
        assertEquals(ONE, queries.detail(other, joined.id()).availablePlaces());
    }

    @Test
    void endpointsRequireAuthenticationAndAcceptRealCitizenJwt() throws Exception {
        mockMvc.perform(get(EVENTS_PATH)).andExpect(status().isUnauthorized());
        Session citizen = register(AuthFixtureConstant.EMAIL);
        String body = EVENT_BODY.formatted(FOOTBALL, ELCHE, ALTET, TITLE, DESCRIPTION, MAPS_URL, TWO, future(), future().plus(ONE, ChronoUnit.HOURS));
        postAuthenticated(EVENTS_PATH, citizen.accessToken(), body).andExpect(status().isCreated());
        mockMvc.perform(get(EVENTS_PATH).header(HttpHeaders.AUTHORIZATION,
                AuthFixtureConstant.BEARER_PREFIX + citizen.accessToken())).andExpect(status().isOk());
    }

    @Test
    void twoCitizensCompeteForLastPlace() throws Exception {
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        assertEquals(ONE, compete(event.id(), List.of(citizen(), citizen())));
        assertEquals(TWO, queries.detail(owner, event.id()).occupiedPlaces());
    }

    @Test
    void tenCitizensCompeteForLastPlace() throws Exception {
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        List<UUID> actors = new ArrayList<>();
        for (int index = ZERO; index < TEN; index++) {
            actors.add(citizen());
        }
        assertEquals(ONE, compete(event.id(), actors));
        assertEquals(TWO, queries.detail(owner, event.id()).occupiedPlaces());
    }

    @Test
    void ordinaryTextChangesRemainAllowedWithParticipants() {
        UUID owner = citizen();
        EventDto event = create(owner, THREE);
        registrations.register(citizen(), event.id());
        EventRequestDto input = new EventRequestDto(FOOTBALL, ELCHE, ALTET, DESCRIPTION, TITLE, MAPS_URL, THREE, event.startsAt(), event.startsAt().plus(ONE, ChronoUnit.HOURS), null);
        EventDto updated = events.update(owner, event.id(), event.revision(), input);
        assertEquals(DESCRIPTION, updated.title());
        assertEquals(TITLE, updated.description());
        assertEquals(TWO, updated.occupiedPlaces());
    }

    @Test
    void hundredCitizensCompeteForTenPlaces() throws Exception {
        UUID owner = citizen();
        EventDto event = create(owner, TEN + ONE);
        List<UUID> actors = new ArrayList<>();
        for (int index = ZERO; index < HUNDRED; index++) {
            actors.add(citizen());
        }
        assertEquals(TEN, compete(event.id(), actors));
        assertEquals(TEN + ONE, queries.detail(owner, event.id()).occupiedPlaces());
    }

    @Test
    void concurrentDuplicateRegistrationHasOnlyOneWinner() throws Exception {
        UUID owner = citizen();
        EventDto event = create(owner, THREE);
        UUID participant = citizen();
        assertEquals(ONE, compete(event.id(), List.of(participant, participant)));
        assertEquals(TWO, queries.detail(owner, event.id()).occupiedPlaces());
    }

    @Test
    void capacityReductionAndRegistrationNeverOverbook() throws Exception {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        List<Callable<Boolean>> tasks = List.of(
                () -> outcome(() -> registrations.register(participant, event.id())),
                () -> outcome(() -> events.update(owner, event.id(), event.revision(), request(ELCHE, ALTET, ONE, event.startsAt()))));
        assertEquals(ONE, concurrent(tasks));
        EventDto result = queries.detail(owner, event.id());
        assertEquals(result.capacity(), result.occupiedPlaces());
    }

    @Test
    void cancellationAndRegistrationNeverLeaveAnActiveRegistrationOnCancelledEvent() throws Exception {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        concurrent(List.of(() -> outcome(() -> registrations.register(participant, event.id())),
                () -> outcome(() -> events.cancel(owner, event.id(), new EventCancellationRequestDto(REASON)))));
        EventDto result = queries.detail(owner, event.id());
        assertEquals(EventStatusEnum.CANCELLED, result.status());
        assertEquals((long) ZERO, result.occupiedPlaces());
    }

    @Test
    void concurrentLeaveAndJoinKeepCapacityConsistent() throws Exception {
        UUID owner = citizen();
        UUID departing = citizen();
        UUID joining = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(departing, event.id());
        concurrent(List.of(() -> outcome(() -> registrations.cancel(departing, event.id())),
                () -> outcome(() -> registrations.register(joining, event.id()))));
        EventDto result = queries.detail(owner, event.id());
        assertTrue(result.occupiedPlaces() >= ONE && result.occupiedPlaces() <= TWO);
        assertEquals(result.capacity() - result.occupiedPlaces(), result.availablePlaces());
    }


    @Test
    void significantChangeReservesPlacesAndNotifiesOnlyOtherParticipants() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, THREE);
        registrations.register(participant, event.id());
        RegistrationDto initial = registration(participant);
        EventDto changed = reschedule(owner, event);
        RegistrationDto pending = registration(participant);
        assertEquals(RegistrationStatusEnum.PENDING_RECONFIRMATION, pending.status());
        assertEquals(Long.valueOf(changed.revision()), pending.reconfirmationRevision());
        assertEquals(TWO, changed.occupiedPlaces());
        assertEquals(ONE, changed.availablePlaces());
        assertEquals(NO_RESULTS, inbox.list(owner, PAGE, SIZE).totalElements());
        assertEquals(ONE_RESULT, inbox.list(participant, PAGE, SIZE).unreadCount());
        NotificationDto notification = notification(participant);
        assertEquals(NotificationTypeEnum.EVENT_CHANGED, notification.type());
        assertEquals(event.startsAt(), notification.previousStartsAt());
        assertEquals(changed.startsAt(), notification.startsAt());
        assertEquals(REASON, notification.reason());
        RegistrationDto reconfirmed = registrations.reconfirm(participant, event.id(), notification.eventRevision());
        assertEquals(RegistrationStatusEnum.CONFIRMED, reconfirmed.status());
        assertEquals(initial.id(), reconfirmed.id());
        assertEquals(initial.registeredAt(), reconfirmed.registeredAt());
        assertNull(reconfirmed.reconfirmationRevision());
    }

    @Test
    void repeatedRescheduleInvalidatesOldReconfirmation() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        EventDto first = reschedule(owner, event);
        EventDto second = reschedule(owner, first);
        expect(HttpStatus.CONFLICT, () -> registrations.reconfirm(participant, event.id(), first.revision()));
        assertEquals(Long.valueOf(SECOND_REVISION), registration(participant).reconfirmationRevision());
        assertEquals(TWO, inbox.list(participant, PAGE, SIZE).totalElements());
        assertEquals(RegistrationStatusEnum.CONFIRMED, registrations.reconfirm(participant, event.id(), second.revision()).status());
    }

    @Test
    void ordinaryEditDoesNotInvalidatePendingReconfirmation() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        EventDto changed = reschedule(owner, event);
        events.update(owner, event.id(), changed.revision(), request(ELCHE, ALTET, THREE, changed.startsAt()));
        assertEquals(ONE_RESULT, inbox.list(participant, PAGE, SIZE).totalElements());
        assertEquals(RegistrationStatusEnum.CONFIRMED, registrations.reconfirm(participant, event.id(), changed.revision()).status());
    }

    @Test
    void cancellationOfPendingRegistrationReleasesPlace() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        EventDto changed = reschedule(owner, event);
        registrations.cancel(participant, event.id());
        assertEquals(ONE, queries.detail(owner, event.id()).availablePlaces());
        assertNull(registration(participant).reconfirmationRevision());
        expect(HttpStatus.CONFLICT, () -> registrations.reconfirm(participant, event.id(), changed.revision()));
    }

    @Test
    void cancellationNotifiesPendingParticipantsAndClearsReconfirmation() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        EventDto changed = reschedule(owner, event);
        events.cancel(owner, event.id(), new EventCancellationRequestDto(REASON));
        assertEquals(TWO, inbox.list(participant, PAGE, SIZE).totalElements());
        assertTrue(inbox.list(participant, PAGE, SIZE).content().stream().anyMatch(item -> item.type() == NotificationTypeEnum.EVENT_CANCELLED));
        assertEquals(RegistrationStatusEnum.CANCELLED, registration(participant).status());
        assertNull(registration(participant).reconfirmationRevision());
        expect(HttpStatus.CONFLICT, () -> registrations.reconfirm(participant, event.id(), changed.revision()));
    }

    @Test
    void pendingRegistrationExpiresAtEventStart() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        EventDto changed = reschedule(owner, event);
        assertEquals(ZERO, expiry.expireDue(changed.startsAt().minus(ONE, ChronoUnit.SECONDS)));
        assertEquals(ONE, expiry.expireDue(changed.startsAt()));
        assertEquals(RegistrationStatusEnum.CANCELLED, registration(participant).status());
        assertEquals(RegistrationStatusEnum.CONFIRMED, registration(owner).status());
    }

    @Test
    void inboxIsPrivateAndReadIsIdempotent() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        reschedule(owner, event);
        UUID notificationId = notification(participant).id();
        expect(HttpStatus.NOT_FOUND, () -> inbox.markRead(owner, notificationId));
        inbox.markRead(participant, notificationId);
        Instant readAt = notification(participant).readAt();
        inbox.markRead(participant, notificationId);
        assertNotNull(readAt);
        assertEquals(readAt, notification(participant).readAt());
        assertEquals(NO_RESULTS, inbox.list(participant, PAGE, SIZE).unreadCount());
    }

    @Test
    void notificationAndReconfirmationEndpointsAcceptRealCitizenJwt() throws Exception {
        Session participant = register(AuthFixtureConstant.EMAIL);
        UUID participantId = userId(participant);
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participantId, event.id());
        EventDto changed = reschedule(owner, event);
        mockMvc.perform(get(NOTIFICATIONS_PATH)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(NOTIFICATIONS_PATH).header(HttpHeaders.AUTHORIZATION, bearer(participant)))
                .andExpect(status().isOk());
        mockMvc.perform(put(NOTIFICATION_READ_PATH, notification(participantId).id())
                .header(HttpHeaders.AUTHORIZATION, bearer(participant))).andExpect(status().isNoContent());
        mockMvc.perform(post(RECONFIRM_PATH, event.id()).param(REVISION_PARAMETER, Long.toString(changed.revision()))
                .header(HttpHeaders.AUTHORIZATION, bearer(participant))).andExpect(status().isOk());
        assertEquals(RegistrationStatusEnum.CONFIRMED, registration(participantId).status());
    }

    @Test
    void pushDeviceBindingAndUnbindingUseAuthenticatedSession() throws Exception {
        Session participant = register(AuthFixtureConstant.EMAIL);
        UUID participantId = userId(participant);
        mockMvc.perform(put(DEVICE_PATH).contentType(MediaType.APPLICATION_JSON)
                .content(DEVICE_BODY.formatted(INSTALLATION_ID))).andExpect(status().isUnauthorized());
        mockMvc.perform(put(DEVICE_PATH).header(HttpHeaders.AUTHORIZATION, bearer(participant))
                .contentType(MediaType.APPLICATION_JSON).content(DEVICE_BODY.formatted(INSTALLATION_ID)))
                .andExpect(status().isNoContent());
        assertEquals(INSTALLATION_ID, push.activeDevices(participantId, clock.instant()).getFirst().installationId());
        mockMvc.perform(delete(DEVICE_PATH).header(HttpHeaders.AUTHORIZATION, bearer(participant)))
                .andExpect(status().isNoContent());
        assertTrue(push.activeDevices(participantId, clock.instant()).isEmpty());
    }

    @Test
    void outboxClaimLeaseAndRetrySurviveProcessFailure() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        reschedule(owner, event);
        Instant now = clock.instant();
        PushClaim initial = push.claim(now).orElseThrow();
        assertTrue(push.claim(now).isEmpty());
        Instant recoveredAt = now.plusSeconds(LEASE_EXPIRY_SECONDS);
        PushClaim recovered = push.claim(recoveredAt).orElseThrow();
        assertEquals(initial.notificationId(), recovered.notificationId());
        push.complete(initial, recoveredAt);
        push.retry(recovered, recoveredAt);
        assertTrue(push.claim(recoveredAt).isEmpty());
        Instant retriedAt = recoveredAt.plusSeconds(RETRY_EXPIRY_SECONDS);
        PushClaim retried = push.claim(retriedAt).orElseThrow();
        push.complete(retried, retriedAt);
        assertTrue(push.claim(retriedAt.plusSeconds(RETRY_EXPIRY_SECONDS)).isEmpty());
        assertEquals(ONE_RESULT, inbox.list(participant, PAGE, SIZE).totalElements());
    }

    @Test
    void searchCombinesGeographySportDateTextAndAvailability() {
        UUID owner = citizen();
        Instant date = future();
        EventDto matching = events.create(owner, new EventRequestDto(FOOTBALL, ELCHE, ALTET, ACCENTED_TITLE, DESCRIPTION, MAPS_URL, TWO, date, date.plus(ONE, ChronoUnit.HOURS), null));
        events.create(owner, request(ELCHE, CARRUS, TWO, date));
        EventFilterDto filter = new EventFilterDto(ELCHE, ALTET, EventOrganizerTypeEnum.PRIVATE, PAGE, SIZE,
                VALENCIAN_COMMUNITY, ALICANTE_PROVINCE, ALTET_POSTAL, FOOTBALL, SportCategoryEnum.TEAM_SPORTS,
                date, date.plus(ONE, ChronoUnit.DAYS), true, TEXT_QUERY);
        assertEquals(List.of(matching.id()), queries.list(owner, filter).events().stream().map(EventDto::id).toList());
    }

    @Test
    void searchDoesNotTreatPercentAsWildcard() {
        UUID owner = citizen();
        create(owner, TWO);
        assertEquals(NO_RESULTS, queries.list(owner, textFilter(WILDCARD_QUERY)).totalElements());
    }

    @Test
    void searchUsesPendingPlacesWhenFilteringAvailability() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        reschedule(owner, event);
        EventFilterDto filter = new EventFilterDto(ELCHE, ALTET, null, PAGE, SIZE, null, null, null,
                null, null, null, null, true, null);
        assertEquals(NO_RESULTS, queries.list(owner, filter).totalElements());
        registrations.cancel(participant, event.id());
        assertEquals(ONE_RESULT, queries.list(owner, filter).totalElements());
    }

    @Test
    void searchRejectsInvalidPostalCodeAndDateRange() {
        UUID owner = citizen();
        EventFilterDto invalidPostal = new EventFilterDto(null, null, null, PAGE, SIZE, null, null, INVALID_POSTAL,
                null, null, null, null, null, null);
        Instant date = future();
        EventFilterDto invalidDate = new EventFilterDto(null, null, null, PAGE, SIZE, null, null, null,
                null, null, date, date, null, null);
        expect(HttpStatus.BAD_REQUEST, () -> queries.list(owner, invalidPostal));
        expect(HttpStatus.BAD_REQUEST, () -> queries.list(owner, invalidDate));
    }

    @Test
    void advancedMunicipalSearchDoesNotEscapeAssignedLocality() {
        TownHallDto hall = halls.register(ELCHE);
        UUID general = municipal(hall, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        UUID local = municipal(hall, MunicipalManagementScopeEnum.LOCALITY, ALTET);
        EventDto own = create(general, TWO);
        events.create(general, request(ELCHE, CARRUS, TWO, future()));
        create(citizen(), TWO);
        EventFilterDto filter = new EventFilterDto(null, null, null, PAGE, SIZE, VALENCIAN_COMMUNITY,
                ALICANTE_PROVINCE, null, FOOTBALL, SportCategoryEnum.TEAM_SPORTS, null, null, true, TITLE);
        assertEquals(List.of(own.id()), queries.list(local, filter).events().stream().map(EventDto::id).toList());
        assertEquals(TWO, queries.list(general, filter).totalElements());
        EventFilterDto outside = new EventFilterDto(null, null, null, PAGE, SIZE, null, OTHER_PROVINCE, null,
                null, null, null, null, null, null);
        assertEquals(NO_RESULTS, queries.list(local, outside).totalElements());
    }

    @Test
    void concurrentReconfirmationAndRescheduleCannotAcceptOutdatedConditions() throws Exception {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        EventDto first = reschedule(owner, event);
        concurrent(List.of(() -> outcome(() -> registrations.reconfirm(participant, event.id(), first.revision())),
                () -> outcome(() -> reschedule(owner, first))));
        assertEquals(RegistrationStatusEnum.PENDING_RECONFIRMATION, registration(participant).status());
        assertEquals(Long.valueOf(SECOND_REVISION), registration(participant).reconfirmationRevision());
        assertEquals(TWO, queries.detail(owner, event.id()).occupiedPlaces());
    }

    @Test
    void dispatcherUsesActiveDeviceAndCompletesDurableOutbox() throws Exception {
        Session participant = register(AuthFixtureConstant.EMAIL);
        UUID participantId = userId(participant);
        mockMvc.perform(put(DEVICE_PATH).header(HttpHeaders.AUTHORIZATION, bearer(participant))
                .contentType(MediaType.APPLICATION_JSON).content(DEVICE_BODY.formatted(INSTALLATION_ID)))
                .andExpect(status().isNoContent());
        UUID owner = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participantId, event.id());
        reschedule(owner, event);
        AtomicInteger deliveries = new AtomicInteger();
        PushDeliveryService dispatcher = new PushDeliveryService(push, installationId -> {
            assertEquals(INSTALLATION_ID, installationId);
            deliveries.incrementAndGet();
            return true;
        }, clock);
        dispatcher.dispatch();
        dispatcher.dispatch();
        assertEquals(ONE, deliveries.get());
        assertEquals(ONE_RESULT, inbox.list(participantId, PAGE, SIZE).totalElements());
    }

    @Test
    void advancedSearchParametersAreBoundOnAuthenticatedRestEndpoint() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        UUID owner = userId(session);
        events.create(owner, new EventRequestDto(FOOTBALL, ELCHE, ALTET, ACCENTED_TITLE, DESCRIPTION, MAPS_URL, TWO, future(), future().plus(ONE, ChronoUnit.HOURS), null));
        mockMvc.perform(get(EVENTS_PATH).header(HttpHeaders.AUTHORIZATION, bearer(session))
                .param(TEXT_PARAM, TEXT_QUERY).param(SPORT_PARAM, Long.toString(FOOTBALL))
                .param(AVAILABLE_PARAM, TRUE_TEXT)).andExpect(status().isOk())
                .andExpect(jsonPath(TOTAL_ELEMENTS_JSON).value(ONE));
    }

    @Test
    void eventRegistrationAndNotificationChangesRollbackTogether() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        assertThrows(IllegalStateException.class, () -> transactions.executeWithoutResult(transaction -> {
            reschedule(owner, event);
            throw new IllegalStateException(ROLLBACK_MESSAGE);
        }));
        assertEquals(event.startsAt(), queries.detail(owner, event.id()).startsAt());
        assertEquals(RegistrationStatusEnum.CONFIRMED, registration(participant).status());
        assertEquals(NO_RESULTS, inbox.list(participant, PAGE, SIZE).totalElements());
    }

    @Test
    void revokedSessionIsNotEligibleForPush() throws Exception {
        Session participant = register(AuthFixtureConstant.EMAIL);
        UUID participantId = userId(participant);
        mockMvc.perform(put(DEVICE_PATH).header(HttpHeaders.AUTHORIZATION, bearer(participant))
                .contentType(MediaType.APPLICATION_JSON).content(DEVICE_BODY.formatted(INSTALLATION_ID)))
                .andExpect(status().isNoContent());
        assertEquals(ONE, push.activeDevices(participantId, clock.instant()).size());
        logout(participant.refreshToken()).andExpect(status().isNoContent());
        assertTrue(push.activeDevices(participantId, clock.instant()).isEmpty());
    }

    @Test
    void filtersReadAndUnreadAndCountsAllPendingAcrossPages() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, THREE);
        registrations.register(participant, event.id());
        EventDto changed = reschedule(owner, event);
        UUID firstId = notification(participant).id();
        inbox.markRead(participant, firstId);
        reschedule(owner, changed);
        assertEquals(ONE_RESULT, inbox.list(participant, PAGE, ONE, NotificationFilterEnum.READ).totalElements());
        assertEquals(ONE_RESULT, inbox.list(participant, PAGE, ONE, NotificationFilterEnum.UNREAD).totalElements());
        assertEquals(ONE_RESULT, inbox.list(participant, PAGE, ONE, NotificationFilterEnum.READ).unreadCount());
        assertEquals(TWO, inbox.list(participant, PAGE, ONE, NotificationFilterEnum.ALL).totalElements());
        assertEquals(ONE_RESULT, inbox.unreadCount(participant).unreadCount());
        NotificationPageDto emptyPage = inbox.list(participant, TEN, ONE, NotificationFilterEnum.UNREAD);
        assertTrue(emptyPage.content().isEmpty());
        assertEquals(ONE_RESULT, emptyPage.totalElements());
        assertEquals(ONE_RESULT, emptyPage.unreadCount());
    }

    @Test
    void deleteReadPreservesUnreadAndReconfirmationAndMarkAllIsIdempotent() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, THREE);
        registrations.register(participant, event.id());
        EventDto changed = reschedule(owner, event);
        inbox.markRead(participant, notification(participant).id());
        EventDto latest = reschedule(owner, changed);
        UUID pendingId = notification(participant).id();
        inbox.deleteRead(participant);
        assertEquals(ONE_RESULT, inbox.list(participant, PAGE, SIZE).totalElements());
        assertEquals(pendingId, notification(participant).id());
        expect(HttpStatus.NOT_FOUND, () -> inbox.delete(owner, pendingId));
        inbox.markAllRead(participant);
        Instant readAt = notification(participant).readAt();
        inbox.markAllRead(participant);
        assertEquals(readAt, notification(participant).readAt());
        assertEquals(NO_RESULTS, inbox.unreadCount(participant).unreadCount());
        inbox.delete(participant, pendingId);
        expect(HttpStatus.NOT_FOUND, () -> inbox.delete(participant, pendingId));
        assertEquals(NO_RESULTS, inbox.list(participant, PAGE, SIZE).totalElements());
        assertEquals(RegistrationStatusEnum.PENDING_RECONFIRMATION, registration(participant).status());
        assertEquals(RegistrationStatusEnum.CONFIRMED, registrations.reconfirm(participant, event.id(), latest.revision()).status());
    }

    @Test
    void expulsionReleasesPlaceRejectsReentryAndPersistsAuditEvenAfterNotificationDeletion() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        RegistrationDto joined = registrations.register(participant, event.id());
        expulsions.expel(owner, event.id(), joined.id());
        expulsions.expel(owner, event.id(), joined.id());
        assertEquals(RegistrationStatusEnum.CANCELLED, registration(participant).status());
        assertEquals(ONE, queries.detail(owner, event.id()).availablePlaces());
        assertEquals(ONE_RESULT, registrationQueries.activeParticipants(owner, event.id(), PAGE, SIZE).totalElements());
        assertEquals(ONE_RESULT, auditCount(joined.id()));
        assertEquals(owner, jdbcTemplate.queryForObject(AUDIT_ACTOR, UUID.class, joined.id()));
        assertEquals(RegistrationStatusEnum.CONFIRMED.name(), jdbcTemplate.queryForObject(AUDIT_PREVIOUS_STATUS, String.class, joined.id()));
        NotificationDto removed = notification(participant);
        assertEquals(NotificationTypeEnum.PARTICIPANT_EXPELLED, removed.type());
        assertEquals(ONE_RESULT, inbox.unreadCount(participant).unreadCount());
        inbox.delete(participant, removed.id());
        expect(HttpStatus.CONFLICT, () -> registrations.register(participant, event.id()));
        assertEquals(ONE_RESULT, auditCount(joined.id()));
        assertTrue(users.existsById(participant));
        registrations.register(citizen(), event.id());
        assertEquals(TWO, queries.detail(owner, event.id()).occupiedPlaces());
    }

    @Test
    void pendingParticipantCanBeExpelledAndCannotReconfirm() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        RegistrationDto joined = registrations.register(participant, event.id());
        EventDto changed = reschedule(owner, event);
        expulsions.expel(owner, event.id(), joined.id());
        assertEquals(RegistrationStatusEnum.CANCELLED, registration(participant).status());
        assertNull(registration(participant).reconfirmationRevision());
        expect(HttpStatus.CONFLICT, () -> registrations.reconfirm(participant, event.id(), changed.revision()));
        assertEquals(RegistrationStatusEnum.PENDING_RECONFIRMATION.name(),
                jdbcTemplate.queryForObject(AUDIT_PREVIOUS_STATUS, String.class, joined.id()));
        assertEquals(TWO, inbox.unreadCount(participant).unreadCount());
        assertEquals(ONE, queries.detail(owner, event.id()).availablePlaces());
    }

    @Test
    void participantDetailsArePrivateAndSelfAndCrossEventExpulsionAreRejected() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, THREE);
        RegistrationDto joined = registrations.register(participant, event.id());
        ParticipantDetailsDto detail = registrationQueries.activeParticipants(owner, event.id(), PAGE, SIZE).items().stream()
                .filter(item -> item.registrationId().equals(joined.id())).findFirst().orElseThrow();
        assertEquals(AuthFixtureConstant.FIRST_NAME, detail.firstName());
        assertNotNull(detail.municipalityName());
        assertNotNull(detail.localityName());
        assertTrue(detail.canExpel());
        UUID ownId = registration(owner).id();
        assertTrue(registrationQueries.activeParticipants(owner, event.id(), PAGE, SIZE).items().stream()
                .anyMatch(item -> item.registrationId().equals(ownId) && !item.canExpel()));
        expect(HttpStatus.FORBIDDEN, () -> registrationQueries.activeParticipants(participant, event.id(), PAGE, SIZE));
        expect(HttpStatus.FORBIDDEN, () -> expulsions.expel(participant, event.id(), joined.id()));
        expect(HttpStatus.CONFLICT, () -> expulsions.expel(owner, event.id(), ownId));
        EventDto other = create(owner, THREE);
        expect(HttpStatus.NOT_FOUND, () -> expulsions.expel(owner, other.id(), joined.id()));
        assertEquals(NO_RESULTS, auditCount(joined.id()));
    }

    @Test
    void municipalExpulsionRespectsLocalityAndHall() {
        TownHallDto hall = halls.register(ELCHE);
        TownHallDto other = halls.register(ALICANTE);
        UUID general = municipal(hall, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        UUID local = municipal(hall, MunicipalManagementScopeEnum.LOCALITY, ALTET);
        UUID stranger = municipal(other, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        EventDto event = events.create(general, request(ELCHE, CARRUS, TWO, future()));
        UUID participant = citizen();
        RegistrationDto joined = registrations.register(participant, event.id());
        expect(HttpStatus.FORBIDDEN, () -> registrationQueries.activeParticipants(local, event.id(), PAGE, SIZE));
        expect(HttpStatus.FORBIDDEN, () -> expulsions.expel(local, event.id(), joined.id()));
        expect(HttpStatus.FORBIDDEN, () -> expulsions.expel(stranger, event.id(), joined.id()));
        expect(HttpStatus.FORBIDDEN, () -> inbox.markAllRead(general));
        assertEquals(ONE_RESULT, registrationQueries.activeParticipants(general, event.id(), PAGE, SIZE).totalElements());
        expulsions.expel(general, event.id(), joined.id());
        assertEquals(TWO, queries.detail(general, event.id()).availablePlaces());
        EventDto localEvent = create(local, TWO);
        RegistrationDto localJoined = registrations.register(participant, localEvent.id());
        expulsions.expel(local, localEvent.id(), localJoined.id());
        assertEquals(ONE_RESULT, auditCount(localJoined.id()));
    }

    @Test
    void expulsionAndNotificationAndAuditRollbackTogether() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        RegistrationDto joined = registrations.register(participant, event.id());
        assertThrows(IllegalStateException.class, () -> transactions.executeWithoutResult(transaction -> {
            expulsions.expel(owner, event.id(), joined.id());
            throw new IllegalStateException(ROLLBACK_MESSAGE);
        }));
        assertEquals(RegistrationStatusEnum.CONFIRMED, registration(participant).status());
        assertEquals(NO_RESULTS, auditCount(joined.id()));
        assertEquals(NO_RESULTS, inbox.unreadCount(participant).unreadCount());
        assertEquals(TWO, queries.detail(owner, event.id()).occupiedPlaces());
    }

    @Test
    void concurrentExpulsionsProduceOneAuditAndNotification() throws Exception {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        RegistrationDto joined = registrations.register(participant, event.id());
        concurrent(List.of(() -> outcome(() -> expulsions.expel(owner, event.id(), joined.id())),
                () -> outcome(() -> expulsions.expel(owner, event.id(), joined.id()))));
        assertEquals(ONE_RESULT, auditCount(joined.id()));
        assertEquals(ONE_RESULT, inbox.unreadCount(participant).unreadCount());
        assertEquals(ONE, queries.detail(owner, event.id()).availablePlaces());
    }

    @Test
    void newNotificationAndParticipantRoutesUseRealJwtAndPreserveLegacyResponse() throws Exception {
        Session owner = register(EMAIL_PATTERN.formatted(UUID.randomUUID()));
        Session participant = register(EMAIL_PATTERN.formatted(UUID.randomUUID()));
        UUID ownerId = userId(owner);
        UUID participantId = userId(participant);
        EventDto event = create(ownerId, TWO);
        RegistrationDto joined = registrations.register(participantId, event.id());
        mockMvc.perform(get(RegistrationApiConstant.ACTIVE_PARTICIPANTS_ENDPOINT, event.id()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(RegistrationApiConstant.ACTIVE_PARTICIPANTS_ENDPOINT, event.id())
                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath(MUNICIPALITY_JSON).isString())
                .andExpect(jsonPath(EMAIL_JSON).doesNotExist());
        mockMvc.perform(delete(RegistrationApiConstant.EXPEL_PARTICIPANT_ENDPOINT, event.id(), joined.id())
                .header(HttpHeaders.AUTHORIZATION, bearer(participant))).andExpect(status().isForbidden());
        mockMvc.perform(delete(RegistrationApiConstant.EXPEL_PARTICIPANT_ENDPOINT, event.id(), joined.id())
                .header(HttpHeaders.AUTHORIZATION, bearer(owner))).andExpect(status().isNoContent());
        mockMvc.perform(get(NOTIFICATIONS_PATH).header(HttpHeaders.AUTHORIZATION, bearer(participant)))
                .andExpect(status().isOk()).andExpect(jsonPath(TOTAL_ELEMENTS_JSON).value(ZERO));
        mockMvc.perform(get(NOTIFICATIONS_PATH).param(NotificationApiConstant.FILTER_PARAM, NotificationFilterEnum.ALL.name())
                .header(HttpHeaders.AUTHORIZATION, bearer(participant)))
                .andExpect(status().isOk()).andExpect(jsonPath(FIRST_TYPE_JSON).value(NotificationTypeEnum.PARTICIPANT_EXPELLED.name()));
        mockMvc.perform(get(NOTIFICATIONS_PATH).param(NotificationApiConstant.FILTER_PARAM, INVALID_FILTER)
                .header(HttpHeaders.AUTHORIZATION, bearer(participant))).andExpect(status().isBadRequest());
        mockMvc.perform(get(NotificationApiConstant.UNREAD_COUNT_PATH).header(HttpHeaders.AUTHORIZATION, bearer(participant)))
                .andExpect(status().isOk()).andExpect(jsonPath(UNREAD_COUNT_JSON).value(ONE));
        UUID notificationId = notification(participantId).id();
        mockMvc.perform(delete(NotificationApiConstant.DETAIL_PATH, notificationId)
                .header(HttpHeaders.AUTHORIZATION, bearer(owner))).andExpect(status().isNotFound());
        mockMvc.perform(put(NotificationApiConstant.MARK_ALL_READ_PATH)
                .header(HttpHeaders.AUTHORIZATION, bearer(participant))).andExpect(status().isNoContent());
        mockMvc.perform(delete(NotificationApiConstant.DELETE_READ_PATH)
                .header(HttpHeaders.AUTHORIZATION, bearer(participant))).andExpect(status().isNoContent());
        assertEquals(NO_RESULTS, inbox.unreadCount(participantId).unreadCount());
        assertEquals(NO_RESULTS, inbox.list(participantId, PAGE, SIZE).totalElements());
    }

    @Test
    void deletingClaimedNotificationCannotRecreateOutboxEntry() {
        UUID owner = citizen();
        UUID participant = citizen();
        EventDto event = create(owner, TWO);
        registrations.register(participant, event.id());
        reschedule(owner, event);
        PushClaim claim = push.claim(clock.instant()).orElseThrow();
        inbox.delete(participant, claim.notificationId());
        push.retry(claim, clock.instant());
        push.complete(claim, clock.instant());
        assertTrue(push.claim(clock.instant().plusSeconds(RETRY_EXPIRY_SECONDS)).isEmpty());
        assertEquals(NO_RESULTS, inbox.list(participant, PAGE, SIZE).totalElements());
    }

    private static final String HISTORY_HTTP_PATH = EVENTS_PATH + "/history";
    private static final String HISTORY_DETAIL_HTTP_PATH = EVENTS_PATH + "/{eventId}";
    private static final String HISTORY_BULK_HTTP_PATH = HISTORY_HTTP_PATH + "/bulk-delete";
    private static final String HISTORY_CLEAR_HTTP_PATH = HISTORY_HTTP_PATH + "/clear";
    private static final String HISTORY_BULK_BODY = "{\"eventIds\":[\"%s\",\"%s\"]}";
    private static final String HISTORY_CLEAR_BODY = "{\"scope\":\"ALL\"}";
    private static final String MUNICIPAL_HISTORY_AUTHORITY = "ROLE_MUNICIPAL_ADMIN";
    private static final String UNSUPPORTED_HISTORY_AUTHORITY = "ROLE_UNSUPPORTED";

    @Test
    void f18HttpMunicipalHistoryDeletionAndClear() throws Exception {
        TownHallDto hall = halls.register(ELCHE);
        UUID general = municipal(hall, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        EventDto single = create(general, TWO);
        EventDto first = create(general, TWO);
        EventDto second = create(general, TWO);
        EventDto finished = create(general, TWO);
        EventDto active = create(general, TWO);
        for (EventDto event : List.of(single, first, second)) {
            events.cancel(general, event.id(), new EventCancellationRequestDto(REASON));
        }
        jdbcTemplate.update(FINISH_EVENT, finished.id());
        mockMvc.perform(get(HISTORY_HTTP_PATH).with(historyMunicipal(general)))
                .andExpect(status().isOk());
        mockMvc.perform(delete(HISTORY_DETAIL_HTTP_PATH, single.id()).with(historyMunicipal(general)))
                .andExpect(status().isNoContent());
        mockMvc.perform(post(HISTORY_BULK_HTTP_PATH).with(historyMunicipal(general))
                .contentType(MediaType.APPLICATION_JSON).content(HISTORY_BULK_BODY.formatted(first.id(), second.id())))
                .andExpect(status().isNoContent());
        mockMvc.perform(post(HISTORY_CLEAR_HTTP_PATH).with(historyMunicipal(general))
                .contentType(MediaType.APPLICATION_JSON).content(HISTORY_CLEAR_BODY))
                .andExpect(status().isNoContent());
        for (EventDto event : List.of(single, first, second, finished)) {
            expect(HttpStatus.NOT_FOUND, () -> queries.detail(general, event.id()));
            assertEquals(ONE_RESULT, jdbcTemplate.queryForObject(DELETION_AUDIT_COUNT, Long.class, event.id()));
        }
        mockMvc.perform(delete(HISTORY_DETAIL_HTTP_PATH, active.id()).with(historyMunicipal(general)))
                .andExpect(status().isConflict());
        assertEquals(EventStatusEnum.PUBLISHED, queries.detail(general, active.id()).status());
    }

    @Test
    void f18HttpMunicipalHistoryRespectsTerritory() throws Exception {
        TownHallDto hall = halls.register(ELCHE);
        TownHallDto other = halls.register(ALICANTE);
        UUID general = municipal(hall, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        UUID local = municipal(hall, MunicipalManagementScopeEnum.LOCALITY, ALTET);
        UUID stranger = municipal(other, MunicipalManagementScopeEnum.MUNICIPALITY, null);
        EventDto own = create(general, TWO);
        EventDto outside = events.create(general, request(ELCHE, CARRUS, TWO, future()));
        for (EventDto event : List.of(own, outside)) {
            events.cancel(general, event.id(), new EventCancellationRequestDto(REASON));
        }
        mockMvc.perform(delete(HISTORY_DETAIL_HTTP_PATH, outside.id()).with(historyMunicipal(local)))
                .andExpect(status().isForbidden()).andExpect(result -> assertNotNull(result.getHandler()));
        mockMvc.perform(delete(HISTORY_DETAIL_HTTP_PATH, own.id()).with(historyMunicipal(stranger)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(HISTORY_BULK_HTTP_PATH).with(historyMunicipal(local))
                .contentType(MediaType.APPLICATION_JSON).content(HISTORY_BULK_BODY.formatted(own.id(), outside.id())))
                .andExpect(status().isForbidden());
        assertEquals(EventStatusEnum.CANCELLED, queries.detail(general, own.id()).status());
        mockMvc.perform(post(HISTORY_CLEAR_HTTP_PATH).with(historyMunicipal(local))
                .contentType(MediaType.APPLICATION_JSON).content(HISTORY_CLEAR_BODY))
                .andExpect(status().isNoContent());
        expect(HttpStatus.NOT_FOUND, () -> queries.detail(general, own.id()));
        assertEquals(EventStatusEnum.CANCELLED, queries.detail(general, outside.id()).status());
    }

    @Test
    void f18HttpCitizenHistoryAcceptsRealJwtAndRejectsForeignEvent() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        UUID owner = userId(session);
        UUID other = citizen();
        EventDto own = create(owner, TWO);
        EventDto foreign = create(other, TWO);
        events.cancel(owner, own.id(), new EventCancellationRequestDto(REASON));
        events.cancel(other, foreign.id(), new EventCancellationRequestDto(REASON));
        mockMvc.perform(delete(HISTORY_DETAIL_HTTP_PATH, foreign.id())
                .header(HttpHeaders.AUTHORIZATION, bearer(session))).andExpect(status().isForbidden());
        mockMvc.perform(delete(HISTORY_DETAIL_HTTP_PATH, own.id())
                .header(HttpHeaders.AUTHORIZATION, bearer(session))).andExpect(status().isNoContent());
        expect(HttpStatus.NOT_FOUND, () -> queries.detail(owner, own.id()));
        assertEquals(EventStatusEnum.CANCELLED, queries.detail(other, foreign.id()).status());
    }

    @Test
    void f18HttpHistoryRejectsAnonymousAndUnsupportedRole() throws Exception {
        UUID id = UUID.randomUUID();
        mockMvc.perform(get(HISTORY_HTTP_PATH)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete(HISTORY_DETAIL_HTTP_PATH, id)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(HISTORY_BULK_HTTP_PATH).contentType(MediaType.APPLICATION_JSON)
                .content(HISTORY_BULK_BODY.formatted(id, UUID.randomUUID()))).andExpect(status().isUnauthorized());
        mockMvc.perform(post(HISTORY_CLEAR_HTTP_PATH).contentType(MediaType.APPLICATION_JSON)
                .content(HISTORY_CLEAR_BODY)).andExpect(status().isUnauthorized());
        RequestPostProcessor unsupported = jwt().jwt(builder -> builder.subject(id.toString()))
                .authorities(new SimpleGrantedAuthority(UNSUPPORTED_HISTORY_AUTHORITY));
        mockMvc.perform(delete(HISTORY_DETAIL_HTTP_PATH, id).with(unsupported))
                .andExpect(status().isForbidden()).andExpect(result -> assertNull(result.getHandler()));
    }

    private RequestPostProcessor historyMunicipal(UUID actor) {
        return jwt().jwt(builder -> builder.subject(actor.toString()))
                .authorities(new SimpleGrantedAuthority(MUNICIPAL_HISTORY_AUTHORITY));
    }

    private long auditCount(UUID registrationId) {
        return jdbcTemplate.queryForObject(AUDIT_COUNT, Long.class, registrationId);
    }

    private EventDto reschedule(UUID owner, EventDto event) {
        EventRequestDto request = new EventRequestDto(event.sportId(), event.municipalityId(), event.localityId(), event.title(), event.description(), event.mapsUrl(), event.capacity(), event.startsAt().plus(CHANGE_HOURS, ChronoUnit.HOURS), event.startsAt().plus(CHANGE_HOURS, ChronoUnit.HOURS).plus(ONE, ChronoUnit.HOURS), REASON);
        return events.update(owner, event.id(), event.revision(), request);
    }

    private RegistrationDto registration(UUID participant) {
        return registrationQueries.own(participant, PAGE, SIZE).items().getFirst();
    }

    private NotificationDto notification(UUID participant) {
        return inbox.list(participant, PAGE, SIZE).content().getFirst();
    }

    private String bearer(Session session) {
        return AuthFixtureConstant.BEARER_PREFIX + session.accessToken();
    }

    private EventFilterDto textFilter(String text) {
        return new EventFilterDto(null, null, null, PAGE, SIZE, null, null, null, null, null, null, null, null, text);
    }

    private UUID citizen() {
        return users.saveAndFlush(new UserEntity(EMAIL_PATTERN.formatted(UUID.randomUUID()), FIXTURE_HASH,
                AuthFixtureConstant.FIRST_NAME, AuthFixtureConstant.LAST_NAME, ELCHE, ALTET, null, clock.instant())).getId();
    }

    private UUID municipal(TownHallDto hall, MunicipalManagementScopeEnum scope, Long locality) {
        UUID id = staff.create(hall.id(), new MunicipalStaffRequestDto(EMAIL_PATTERN.formatted(UUID.randomUUID()),
                AuthFixtureConstant.FIRST_NAME, AuthFixtureConstant.LAST_NAME, scope, locality)).staff().userId();
        // Service-level fixture only; F6/F7 suites exercise real TOTP and JWT.
        transactions.executeWithoutResult(transaction -> {
            UserEntity user = users.findById(id).orElseThrow();
            user.completeMunicipalPasswordChange(passwords.encode(AuthFixtureConstant.PASSWORD), clock.instant());
            user.completeMunicipalMfaEnrollment(clock.instant());
        });
        return id;
    }

    private EventDto create(UUID actor, int capacity) {
        return events.create(actor, request(ELCHE, ALTET, capacity, future()));
    }

    private EventRequestDto request(long municipality, long locality, int capacity, Instant date) {
        return new EventRequestDto(FOOTBALL, municipality, locality, TITLE, DESCRIPTION, MAPS_URL, capacity, date, date.plus(ONE, ChronoUnit.HOURS), null);
    }

    private Instant future() {
        return clock.instant().plus(FUTURE_DAYS, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MICROS);
    }

    private EventFilterDto filter(Long locality) {
        return new EventFilterDto(null, locality, null, PAGE, SIZE);
    }

    private void expect(HttpStatus status, Runnable call) {
        assertEquals(status, assertThrows(ResponseStatusException.class, call::run).getStatusCode());
    }

    private int compete(UUID event, List<UUID> actors) throws Exception {
        List<Callable<Boolean>> tasks = actors.stream().<Callable<Boolean>>map(actor ->
                () -> outcome(() -> registrations.register(actor, event))).toList();
        return concurrent(tasks);
    }

    private int concurrent(List<Callable<Boolean>> tasks) throws Exception {
        CountDownLatch start = new CountDownLatch(ONE);
        try (ExecutorService executor = Executors.newFixedThreadPool(Math.min(WORKERS, tasks.size()))) {
            List<Future<Boolean>> results = new ArrayList<>();
            for (Callable<Boolean> task : tasks) {
                results.add(executor.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            int successes = ZERO;
            for (Future<Boolean> result : results) {
                if (result.get(TIMEOUT, TimeUnit.SECONDS)) {
                    successes++;
                }
            }
            return successes;
        }
    }

    private boolean outcome(Runnable action) {
        try {
            action.run();
            return true;
        } catch (ResponseStatusException exception) {
            assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
            return false;
        }
    }
}
