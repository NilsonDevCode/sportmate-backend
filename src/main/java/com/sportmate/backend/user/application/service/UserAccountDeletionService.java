package com.sportmate.backend.user.application.service;

import com.sportmate.backend.auth.application.exception.CredentialAttemptException;
import com.sportmate.backend.event.application.service.EventLifecycleService;
import com.sportmate.backend.user.application.constant.UserAccountConstant;
import com.sportmate.backend.user.application.dto.DeleteAccountRequestDto;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Cancels future activity and deletes a citizen account and its sessions. */
@Service
public class UserAccountDeletionService {

    private final UserAccountSecurityService accountSecurityService;
    private final UserRepository repository;
    private final EventLifecycleService events;

    public UserAccountDeletionService(
            UserAccountSecurityService accountSecurityService,
            UserRepository repository,
            EventLifecycleService events
    ) {
        this.accountSecurityService = accountSecurityService;
        this.repository = repository;
        this.events = events;
    }

    @Transactional(noRollbackFor = CredentialAttemptException.class)
    public void deleteOwnAccount(UUID userId, DeleteAccountRequestDto request) {
        UserEntity user = accountSecurityService.lockEnabledUser(userId);
        requireCitizen(user);
        accountSecurityService.verifyCurrentPassword(user, request.currentPassword());

        events.beforeCitizenDeletion(userId);
        repository.delete(user);
        repository.flush();
    }

    private void requireCitizen(UserEntity user) {
        if (user.getRole() != UserRoleEnum.CITIZEN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    UserAccountConstant.ACCOUNT_DELETION_FORBIDDEN_MESSAGE
            );
        }
    }
}
