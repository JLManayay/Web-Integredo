package com.fitsync.domain.tracking;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Servicio de dominio: reglas del registro diario y cálculo de la adherencia semanal.
 * Desde la 2.2 tiene en cuenta los entrenos movidos de día (WorkoutMove):
 * el día original deja de esperar ese entreno y el día destino lo suma.
 */
public final class AdherenceTracker {

    private AdherenceTracker() {
    }

    // ---- qué toca un día concreto ----

    /** El entreno propio de ese día (según la rutina) sigue ahí, es decir, no se movió. */
    public static boolean regularWorkoutOn(WeekSchedule schedule, LocalDate date, List<WorkoutMove> moves) {
        return schedule.isTrainingDay(date.getDayOfWeek())
            && moves.stream().noneMatch(m -> m.fromDate().equals(date) && m.programId().equals(schedule.programId()));
    }

    public static List<WorkoutMove> movedInto(LocalDate date, List<WorkoutMove> moves) {
        return moves.stream().filter(m -> m.toDate().equals(date)).toList();
    }

    public static int workoutsOn(WeekSchedule schedule, LocalDate date, List<WorkoutMove> moves) {
        return (regularWorkoutOn(schedule, date, moves) ? 1 : 0) + movedInto(date, moves).size();
    }

    /** Las dosis post-entreno van los días en que de verdad se entrena (incluidos los movidos). */
    public static List<PlannedDose> dosesFor(WeekSchedule schedule, LocalDate date, List<WorkoutMove> moves) {
        boolean trains = workoutsOn(schedule, date, moves) > 0;
        return schedule.doses().stream()
            .filter(d -> !d.postWorkout() || trains)
            .sorted(Comparator.comparing(PlannedDose::time))
            .toList();
    }

    public static int expectedFor(WeekSchedule schedule, LocalDate date, List<WorkoutMove> moves) {
        return workoutsOn(schedule, date, moves) + dosesFor(schedule, date, moves).size();
    }

    // ---- registro ----

    public static void ensureCanCheckIn(WeekSchedule schedule, LocalDate date, CheckInKind kind,
                                        UUID refId, LocalDate today) {
        ensureCanCheckIn(schedule, List.of(), date, kind, refId, today);
    }

    /**
     * Un entreno se marca con el id del programa (el propio de ese día) o con el id del cambio
     * (el entreno que se movió a ese día).
     */
    public static void ensureCanCheckIn(WeekSchedule schedule, List<WorkoutMove> moves, LocalDate date,
                                        CheckInKind kind, UUID refId, LocalDate today) {
        if (date.isAfter(today)) {
            throw new InvalidCheckInException("No puedes registrar un día que todavía no llega.");
        }
        if (kind == CheckInKind.WORKOUT) {
            if (movedInto(date, moves).stream().anyMatch(m -> m.id().equals(refId))) {
                return;
            }
            if (!schedule.isTrainingDay(date.getDayOfWeek())) {
                throw new InvalidCheckInException("Ese día es de descanso en tu rutina.");
            }
            if (!refId.equals(schedule.programId())) {
                throw new InvalidCheckInException("El entrenamiento no corresponde al programa seleccionado.");
            }
            if (!regularWorkoutOn(schedule, date, moves)) {
                throw new InvalidCheckInException("El entreno de ese día se movió a otro día; márcalo allí.");
            }
        } else {
            boolean planned = dosesFor(schedule, date, moves).stream().anyMatch(d -> d.id().equals(refId));
            if (!planned) {
                throw new InvalidCheckInException(
                    "Esa dosis no corresponde a ese día (las post-entreno solo van en días de entrenamiento).");
            }
        }
    }

    /** true si el entreno con esa referencia (programa o cambio) se marcó en esa fecha. */
    public static boolean workoutDone(List<CheckIn> checkIns, LocalDate date, UUID refId) {
        return checkIns.stream().anyMatch(c -> c.kind() == CheckInKind.WORKOUT
            && c.date().equals(date) && c.refId().equals(refId));
    }

    // ---- adherencia ----

    public static WeeklyAdherence weekly(LocalDate weekStart, WeekSchedule schedule,
                                         List<CheckIn> checkIns, LocalDate today) {
        return weekly(weekStart, schedule, List.of(), checkIns, today);
    }

    /** Adherencia de la semana que empieza en weekStart, contando solo hasta "today". */
    public static WeeklyAdherence weekly(LocalDate weekStart, WeekSchedule schedule, List<WorkoutMove> moves,
                                         List<CheckIn> checkIns, LocalDate today) {
        List<WeeklyAdherence.DayAdherence> days = new ArrayList<>();
        int expected = 0;
        int done = 0;
        for (int i = 0; i < 7; i++) {
            LocalDate date = weekStart.plusDays(i);
            if (date.isAfter(today)) {
                break;
            }
            int dayExpected = expectedFor(schedule, date, moves);
            int dayDone = doneOn(date, schedule, moves, checkIns);
            days.add(new WeeklyAdherence.DayAdherence(date, dayExpected, dayDone));
            expected += dayExpected;
            done += dayDone;
        }
        int percent = expected == 0 ? 0 : Math.round(done * 100f / expected);
        return new WeeklyAdherence(weekStart, expected, done, percent, days);
    }

    private static int doneOn(LocalDate date, WeekSchedule schedule, List<WorkoutMove> moves, List<CheckIn> checkIns) {
        int count = 0;
        if (regularWorkoutOn(schedule, date, moves) && workoutDone(checkIns, date, schedule.programId())) {
            count++;
        }
        for (WorkoutMove m : movedInto(date, moves)) {
            if (workoutDone(checkIns, date, m.id())) {
                count++;
            }
        }
        for (PlannedDose d : dosesFor(schedule, date, moves)) {
            boolean taken = checkIns.stream().anyMatch(c -> c.kind() == CheckInKind.DOSE
                && c.date().equals(date) && c.refId().equals(d.id()));
            if (taken) {
                count++;
            }
        }
        return count;
    }
}
