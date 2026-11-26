package com.fitsync.infrastructure.progress;

import com.fitsync.domain.progress.WeightLog;
import com.fitsync.domain.progress.WeightLogRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class WeightLogRepositoryJpaAdapter implements WeightLogRepository {

    private final SpringDataWeightLogJpaRepository jpa;

    public WeightLogRepositoryJpaAdapter(SpringDataWeightLogJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public WeightLog save(WeightLog l) {
        jpa.save(new WeightLogJpaEntity(l.id(), l.userId(), l.exerciseName(), l.date(),
            l.weightKg(), l.sets(), l.reps(), l.note()));
        return l;
    }

    @Override
    public Optional<WeightLog> findById(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public void delete(WeightLog log) {
        jpa.deleteById(log.id());
    }

    @Override
    public List<WeightLog> findAllByUserId(UUID userId) {
        return jpa.findByUserIdOrderByLogDateAsc(userId).stream().map(this::toDomain).toList();
    }

    private WeightLog toDomain(WeightLogJpaEntity e) {
        return WeightLog.reconstruct(e.getId(), e.getUserId(), e.getExerciseName(), e.getLogDate(),
            e.getWeightKg(), e.getSets(), e.getReps(), e.getNote());
    }
}
