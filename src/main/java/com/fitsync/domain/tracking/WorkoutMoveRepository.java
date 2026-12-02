package com.fitsync.domain.tracking;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkoutMoveRepository {

    WorkoutMove save(WorkoutMove move);

    Optional<WorkoutMove> findById(UUID id);

    void delete(WorkoutMove move);

    List<WorkoutMove> findByUserAndProgram(UUID userId, UUID programId);
}
