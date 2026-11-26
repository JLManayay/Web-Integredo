package com.fitsync.infrastructure.progress;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "exercise_logs")
public class WeightLogJpaEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "exercise_name", nullable = false)
    private String exerciseName;

    @Column(name = "log_date", nullable = false)
    private LocalDate logDate;

    @Column(name = "weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal weightKg;

    @Column(nullable = false)
    private int sets;

    @Column(nullable = false)
    private int reps;

    private String note;

    protected WeightLogJpaEntity() {
    }

    public WeightLogJpaEntity(UUID id, UUID userId, String exerciseName, LocalDate logDate,
                              BigDecimal weightKg, int sets, int reps, String note) {
        this.id = id;
        this.userId = userId;
        this.exerciseName = exerciseName;
        this.logDate = logDate;
        this.weightKg = weightKg;
        this.sets = sets;
        this.reps = reps;
        this.note = note;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getExerciseName() { return exerciseName; }
    public LocalDate getLogDate() { return logDate; }
    public BigDecimal getWeightKg() { return weightKg; }
    public int getSets() { return sets; }
    public int getReps() { return reps; }
    public String getNote() { return note; }
}
