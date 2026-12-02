package com.fitsync.infrastructure.tracking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataWorkoutMoveJpaRepository extends JpaRepository<WorkoutMoveJpaEntity, UUID> {

    List<WorkoutMoveJpaEntity> findByUserIdAndProgramId(UUID userId, UUID programId);
}
