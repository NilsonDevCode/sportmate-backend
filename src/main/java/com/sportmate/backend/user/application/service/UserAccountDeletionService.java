package com.sportmate.backend.user.application.service;

import com.sportmate.backend.auth.application.exception.CredentialAttemptException;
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

/** Deletes a citizen account and its dependent sessions in the F5 schema. */
@Service
public class UserAccountDeletionService {

    private final UserAccountSecurityService accountSecurityService;
    private final UserRepository repository;

    public UserAccountDeletionService(
            UserAccountSecurityService accountSecurityService,
            UserRepository repository
    ) {
        this.accountSecurityService = accountSecurityService;
        this.repository = repository;
    }

    @Transactional(noRollbackFor = CredentialAttemptException.class)
    public void deleteOwnAccount(UUID userId, DeleteAccountRequestDto request) {
        UserEntity user = accountSecurityService.lockEnabledUser(userId);
        requireCitizen(user);
        accountSecurityService.verifyCurrentPassword(user, request.currentPassword());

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
