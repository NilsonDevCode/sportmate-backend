package com.sportmate.backend.registration.infrastructure.persistence.repository;

import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import com.sportmate.backend.registration.infrastructure.persistence.entity.EventRegistrationEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRegistrationRepository extends JpaRepository<EventRegistrationEntity, UUID> {

    Optional<EventRegistrationEntity> findByIdAndEventId(UUID id, UUID eventId);

    Optional<EventRegistrationEntity> findByEventIdAndUserId(UUID eventId, UUID userId);

    long countByEventIdAndStatusIn(UUID eventId, Collection<RegistrationStatusEnum> statuses);

    List<EventRegistrationEntity> findAllByEventIdAndStatusIn(UUID eventId, Collection<RegistrationStatusEnum> statuses);

    Page<EventRegistrationEntity> findAllByEventIdOrderByRegisteredAtAscIdAsc(UUID eventId, Pageable pageable);

    Page<EventRegistrationEntity> findAllByUserIdOrderByRegisteredAtDescIdAsc(UUID userId, Pageable pageable);
}
