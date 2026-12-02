package com.fitsync.infrastructure.tracking;

import com.fitsync.domain.tracking.WorkoutMove;
import com.fitsync.domain.tracking.WorkoutMoveRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class WorkoutMoveRepositoryJpaAdapter implements WorkoutMoveRepository {

    private final SpringDataWorkoutMoveJpaRepository jpa;

    public WorkoutMoveRepositoryJpaAdapter(SpringDataWorkoutMoveJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public WorkoutMove save(WorkoutMove m) {
        jpa.save(new WorkoutMoveJpaEntity(m.id(), m.userId(), m.programId(), m.fromDate(), m.toDate()));
        return m;
    }

    @Override
    public Optional<WorkoutMove> findById(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public void delete(WorkoutMove move) {
        jpa.deleteById(move.id());
    }

    @Override
    public List<WorkoutMove> findByUserAndProgram(UUID userId, UUID programId) {
        if (programId == null) {
            return List.of();
        }
        return jpa.findByUserIdAndProgramId(userId, programId).stream().map(this::toDomain).toList();
    }

    private WorkoutMove toDomain(WorkoutMoveJpaEntity e) {
        return new WorkoutMove(e.getId(), e.getUserId(), e.getProgramId(), e.getFromDate(), e.getToDate());
    }
}
