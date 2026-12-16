package com.sportmate.backend.sport.infrastructure.persistence.repository;

import com.sportmate.backend.sport.infrastructure.persistence.entity.SportEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

/** Exposes catalogue reads only; no save or delete operations. */
public interface SportRepository extends Repository<SportEntity, Long> {

    List<SportEntity> findAllByOrderByNameAscIdAsc();

    Optional<SportEntity> findById(Long id);
}
