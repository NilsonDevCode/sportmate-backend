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
import com.sportmate.backend.registration.application.dto.RegistrationDto;
import com.sportmate.backend.registration.application.service.RegistrationCommandService;
import com.sportmate.backend.registration.application.service.RegistrationQueryService;
import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
             "mapsUrl":"%s","capacity":%d,"startsAt":"%s"}
            """;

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
            MunicipalStaffAdministrationService staff, TransactionTemplate transactions, PasswordEncoder passwords, Clock clock) {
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
        EventRequestDto input = new EventRequestDto(UNKNOWN_SPORT, ELCHE, ALTET, TITLE, DESCRIPTION, MAPS_URL, TWO, future());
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
        EventRequestDto input = new EventRequestDto(FOOTBALL, ELCHE, ALTET, TITLE, DESCRIPTION, SPOOFED_URL, TWO, future());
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
    void significantChangesWithParticipantsAreDeferredUntilReconfirmationPhase() {
        UUID owner = citizen();
        EventDto event = create(owner, THREE);
        registrations.register(citizen(), event.id());
        expect(HttpStatus.CONFLICT, () -> events.update(owner, event.id(), event.revision(),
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
        assertEquals(ONE, queries.detail(other, joined.id()).availablePlaces());
    }

    @Test
    void endpointsRequireAuthenticationAndAcceptRealCitizenJwt() throws Exception {
        mockMvc.perform(get(EVENTS_PATH)).andExpect(status().isUnauthorized());
        Session citizen = register(AuthFixtureConstant.EMAIL);
        String body = EVENT_BODY.formatted(FOOTBALL, ELCHE, ALTET, TITLE, DESCRIPTION, MAPS_URL, TWO, future());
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
        EventRequestDto input = new EventRequestDto(FOOTBALL, ELCHE, ALTET, DESCRIPTION, TITLE,
                MAPS_URL, THREE, event.startsAt());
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
        return new EventRequestDto(FOOTBALL, municipality, locality, TITLE, DESCRIPTION, MAPS_URL, capacity, date);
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
