package com.fitsync.domain.tracking;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Entreno que no se hizo en su día y se pasa a otro de la misma semana.
 * Solo afecta a esa semana: la rutina y los demás días no cambian.
 */
public record WorkoutMove(UUID id, UUID userId, UUID programId, LocalDate fromDate, LocalDate toDate) {

    public WorkoutMove {
        Objects.requireNonNull(id);
        Objects.requireNonNull(programId);
        Objects.requireNonNull(fromDate);
        Objects.requireNonNull(toDate);
    }

    /**
     * Valida y crea el cambio.
     * @param fromDone si el entreno de ese día ya se marcó como cumplido
     * @param moves    cambios que ya existen para ese programa
     */
    public static WorkoutMove plan(UUID userId, WeekSchedule schedule, LocalDate from, LocalDate to,
                                   LocalDate today, boolean fromDone, List<WorkoutMove> moves) {
        if (schedule.programId() == null || !schedule.isTrainingDay(from.getDayOfWeek())) {
            throw new InvalidCheckInException("Ese día no tiene un entreno que mover.");
        }
        if (from.equals(to)) {
            throw new InvalidCheckInException("Elige un día distinto al original.");
        }
        if (!weekOf(from).equals(weekOf(to))) {
            throw new InvalidCheckInException("Solo puedes mover un entreno a otro día de la misma semana.");
        }
        if (to.isBefore(today)) {
            throw new InvalidCheckInException("No puedes mover un entreno a un día que ya pasó.");
        }
        if (fromDone) {
            throw new InvalidCheckInException("Ese entreno ya está cumplido; no hace falta moverlo.");
        }
        boolean alreadyMoved = moves.stream()
            .anyMatch(m -> m.programId().equals(schedule.programId()) && m.fromDate().equals(from));
        if (alreadyMoved) {
            throw new InvalidCheckInException("Ese entreno ya se movió a otro día.");
        }
        return new WorkoutMove(UUID.randomUUID(), userId, schedule.programId(), from, to);
    }

    /** Día de la rutina que se hace (por ejemplo, el entreno del lunes). */
    public DayOfWeek programDay() {
        return fromDate.getDayOfWeek();
    }

    public static LocalDate weekOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
