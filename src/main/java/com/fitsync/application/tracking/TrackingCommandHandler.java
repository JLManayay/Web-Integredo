package com.fitsync.application.tracking;

import com.fitsync.domain.tracking.*;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class TrackingCommandHandler {

    private final CheckInRepository checkIns;
    private final WorkoutMoveRepository moves;
    private final ScheduleAssembler assembler;
    private final Clock clock;

    public TrackingCommandHandler(CheckInRepository checkIns, WorkoutMoveRepository moves,
                                  ScheduleAssembler assembler, Clock clock) {
        this.checkIns = checkIns;
        this.moves = moves;
        this.assembler = assembler;
        this.clock = clock;
    }

    public void handle(CheckInCommand c) {
        var existing = checkIns.find(c.userId(), c.date(), c.kind(), c.refId());
        if (!c.done()) {
            existing.ifPresent(checkIns::delete);
            return;
        }
        if (existing.isPresent()) {
            return;
        }
        WeekSchedule schedule = assembler.build(c.userId(), c.programId(), c.planId());
        List<WorkoutMove> programMoves = moves.findByUserAndProgram(c.userId(), c.programId());
        AdherenceTracker.ensureCanCheckIn(schedule, programMoves, c.date(), c.kind(), c.refId(), LocalDate.now(clock));
        checkIns.save(new CheckIn(UUID.randomUUID(), c.userId(), c.date(), c.kind(), c.refId()));
    }

    public WorkoutMove handle(MoveWorkoutCommand c) {
        WeekSchedule schedule = assembler.build(c.userId(), c.programId(), c.planId());
        boolean fromDone = checkIns.find(c.userId(), c.from(), CheckInKind.WORKOUT, c.programId()).isPresent();
        WorkoutMove move = WorkoutMove.plan(c.userId(), schedule, c.from(), c.to(), LocalDate.now(clock),
            fromDone, moves.findByUserAndProgram(c.userId(), c.programId()));
        return moves.save(move);
    }

    /** Deshace el cambio; el entreno vuelve a su día original. */
    public void cancelMove(UUID userId, UUID moveId) {
        WorkoutMove move = moves.findById(moveId)
            .filter(m -> m.userId().equals(userId))
            .orElseThrow(() -> new InvalidCheckInException("Ese cambio de día no existe."));
        if (checkIns.find(userId, move.toDate(), CheckInKind.WORKOUT, move.id()).isPresent()) {
            throw new InvalidCheckInException("Ese entreno ya está marcado como cumplido; desmárcalo antes de devolverlo a su día.");
        }
        moves.delete(move);
    }
}
