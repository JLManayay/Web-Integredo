package com.fitsync.domain.progress;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WeightLogRepository {

    WeightLog save(WeightLog log);

    Optional<WeightLog> findById(UUID id);

    void delete(WeightLog log);

    /** Todos los registros del usuario, del más antiguo al más reciente. */
    List<WeightLog> findAllByUserId(UUID userId);
}
