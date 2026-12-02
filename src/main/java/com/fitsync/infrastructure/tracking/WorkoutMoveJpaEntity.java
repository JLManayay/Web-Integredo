package com.fitsync.infrastructure.tracking;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "workout_moves")
public class WorkoutMoveJpaEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "program_id", nullable = false)
    private UUID programId;

    @Column(name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column(name = "to_date", nullable = false)
    private LocalDate toDate;

    protected WorkoutMoveJpaEntity() {
    }

    public WorkoutMoveJpaEntity(UUID id, UUID userId, UUID programId, LocalDate fromDate, LocalDate toDate) {
        this.id = id;
        this.userId = userId;
        this.programId = programId;
        this.fromDate = fromDate;
        this.toDate = toDate;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public UUID getProgramId() { return programId; }
    public LocalDate getFromDate() { return fromDate; }
    public LocalDate getToDate() { return toDate; }
}
