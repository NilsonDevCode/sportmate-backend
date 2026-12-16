package com.sportmate.backend.operator.application.service;

import com.sportmate.backend.auth.application.service.MunicipalCredentialAdministrationService;
import com.sportmate.backend.operator.application.constant.OperatorConstant;
import com.sportmate.backend.operator.application.dto.OperatorAuditDto;
import com.sportmate.backend.operator.application.dto.OperatorMunicipalityDto;
import com.sportmate.backend.operator.application.dto.OperatorStatisticsDto;
import com.sportmate.backend.operator.application.dto.OperatorUserDto;
import com.sportmate.backend.operator.domain.enumeration.OperatorActionEnum;
import com.sportmate.backend.operator.infrastructure.persistence.repository.OperatorRepository;
import com.sportmate.backend.townhall.application.dto.MunicipalLocalityDto;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffDto;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffProvisionDto;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffRequestDto;
import com.sportmate.backend.townhall.application.dto.TownHallDto;
import com.sportmate.backend.townhall.application.service.MunicipalStaffAdministrationService;
import com.sportmate.backend.townhall.application.service.TownHallRegistrationService;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Trusted CLI facade; deliberately has no HTTP controller. */
@Service
public class OperatorAdministrationService {

    private final OperatorAuditService audit;
    private final OperatorRepository repository;
    private final TownHallRegistrationService halls;
    private final TownHallRepository hallRepository;
    private final MunicipalStaffAdministrationService staff;
    private final MunicipalCredentialAdministrationService credentials;
    private final OperatorAccountService accounts;
    private final Clock clock;

    public OperatorAdministrationService(OperatorAuditService audit, OperatorRepository repository,
            TownHallRegistrationService halls, TownHallRepository hallRepository,
            MunicipalStaffAdministrationService staff, MunicipalCredentialAdministrationService credentials,
            OperatorAccountService accounts, Clock clock) {
        this.audit = audit;
        this.repository = repository;
        this.halls = halls;
        this.hallRepository = hallRepository;
        this.staff = staff;
        this.credentials = credentials;
        this.accounts = accounts;
        this.clock = clock;
    }

    public TownHallDto registerHall(long municipalityId) {
        return audit.execute(OperatorActionEnum.REGISTER_TOWN_HALL, Long.toString(municipalityId),
                () -> halls.register(municipalityId), hall -> hall.id().toString());
    }

    public List<TownHallDto> halls() {
        return audit.execute(OperatorActionEnum.LIST_TOWN_HALLS, OperatorConstant.GLOBAL_TARGET, halls::listAll);
    }

    public void retireHall(UUID hallId) {
        audit.executeMutation(OperatorActionEnum.RETIRE_TOWN_HALL, hallId.toString(), () -> staff.retireTownHall(hallId));
    }

    public MunicipalStaffProvisionDto createStaff(UUID hallId, MunicipalStaffRequestDto request) {
        return audit.execute(OperatorActionEnum.CREATE_MUNICIPAL_ADMIN, hallId.toString(),
                () -> staff.create(hallId, request), result -> result.staff().userId().toString());
    }

    public MunicipalStaffDto updateStaff(UUID hallId, UUID userId, MunicipalStaffRequestDto request) {
        return audit.execute(OperatorActionEnum.UPDATE_MUNICIPAL_ADMIN, userId.toString(),
                () -> staff.update(hallId, userId, request));
    }

    public void disableStaff(UUID hallId, UUID userId) {
        audit.executeMutation(OperatorActionEnum.DISABLE_MUNICIPAL_ADMIN, userId.toString(),
                () -> staff.disable(hallId, userId));
    }

    public void deleteStaff(UUID hallId, UUID userId) {
        audit.executeMutation(OperatorActionEnum.DELETE_MUNICIPAL_ADMIN, userId.toString(),
                () -> staff.delete(hallId, userId));
    }

    public String resetPassword(UUID userId) {
        return audit.execute(OperatorActionEnum.RESET_MUNICIPAL_PASSWORD, userId.toString(),
                () -> credentials.resetPassword(userId));
    }

    public void resetMfa(UUID userId) {
        audit.executeMutation(OperatorActionEnum.RESET_MUNICIPAL_MFA, userId.toString(),
                () -> credentials.resetMfa(userId));
    }

    public List<OperatorUserDto> users(String email, int page) {
        return audit.execute(OperatorActionEnum.LIST_USERS, OperatorConstant.GLOBAL_TARGET,
                () -> repository.users(email, page));
    }

    public void disableUser(UUID userId) {
        audit.executeMutation(OperatorActionEnum.DISABLE_USER, userId.toString(), () -> accounts.disable(userId));
    }

    public void revokeSessions(UUID userId) {
        audit.executeMutation(OperatorActionEnum.REVOKE_SESSIONS, userId.toString(), () -> accounts.revokeSessions(userId));
    }

    public OperatorStatisticsDto statistics() {
        return audit.execute(OperatorActionEnum.VIEW_STATISTICS, OperatorConstant.GLOBAL_TARGET,
                () -> repository.statistics(clock.instant()));
    }

    public List<OperatorAuditDto> audit(int page) {
        return audit.execute(OperatorActionEnum.VIEW_AUDIT, OperatorConstant.GLOBAL_TARGET, () -> repository.audit(page));
    }

    public List<OperatorMunicipalityDto> municipalities(String name) {
        return repository.municipalities(name);
    }

    public List<MunicipalLocalityDto> localities(UUID hallId) {
        return hallRepository.listMunicipalLocalities(halls.getDetails(hallId).municipalityId());
    }

    public List<MunicipalStaffDto> staff(UUID hallId) {
        return audit.execute(OperatorActionEnum.LIST_USERS, hallId.toString(), () -> staff.list(hallId));
    }
}
