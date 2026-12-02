package com.fitsync.application.tracking;

import com.fitsync.application.identity.PlanRequiredException;
import com.fitsync.domain.progress.WeightLog;
import com.fitsync.domain.progress.WeightLogRepository;
import com.fitsync.domain.tracking.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;

/**
 * Detalle de una semana para Progreso y para el tablero de Semana: cada día con sus entrenos
 * (cumplido, pendiente, movido...), las dosis y los pesos registrados, más un resumen.
 * Junta datos de Seguimiento y de Progreso (pesos), por eso vive en la capa de aplicación.
 */
@Service
public class WeekReview {

    public enum SessionStatus { DONE, TODAY, PENDING, MISSED, FUTURE, MOVED_AWAY }

    public record SessionDetail(UUID refId, DayOfWeek programDay, LocalDate fromDate, LocalDate toDate, SessionStatus status) {}

    public record DayDetail(LocalDate date, List<SessionDetail> sessions, int dosesExpected, int dosesDone, int weightsLogged) {}

    public record WeekDetail(LocalDate weekStart, boolean current, WeeklyAdherence adherence, int workoutsPlanned,
                             int workoutsDone, int weightsLogged, int records, List<DayDetail> days) {}

    private final CheckInRepository checkIns;
    private final WorkoutMoveRepository moves;
    private final WeightLogRepository weights;
    private final ScheduleAssembler assembler;
    private final Clock clock;

    public WeekReview(CheckInRepository checkIns, WorkoutMoveRepository moves, WeightLogRepository weights,
                      ScheduleAssembler assembler, Clock clock) {
        this.checkIns = checkIns;
        this.moves = moves;
        this.weights = weights;
        this.assembler = assembler;
        this.clock = clock;
    }

    public WeekDetail week(UUID userId, UUID programId, UUID planId, LocalDate anyDayOfWeek, boolean pro) {
        LocalDate today = LocalDate.now(clock);
        LocalDate thisMonday = WorkoutMove.weekOf(today);
        LocalDate monday = WorkoutMove.weekOf(anyDayOfWeek == null ? today : anyDayOfWeek);
        if (monday.isAfter(thisMonday)) {
            monday = thisMonday;
        }
        if (!pro && !monday.equals(thisMonday)) {
            throw new PlanRequiredException("Ver semanas anteriores es parte del plan Pro.");
        }
        LocalDate sunday = monday.plusDays(6);
        WeekSchedule schedule = assembler.build(userId, programId, planId);
        List<WorkoutMove> programMoves = moves.findByUserAndProgram(userId, programId);
        List<CheckIn> week = checkIns.findBetween(userId, monday, sunday);
        List<WeightLog> allLogs = weights.findAllByUserId(userId);

        List<DayDetail> days = new ArrayList<>();
        int done = 0;
        int weekLogs = 0;
        for (int i = 0; i < 7; i++) {
            LocalDate date = monday.plusDays(i);
            List<SessionDetail> sessions = new ArrayList<>();
            if (schedule.isTrainingDay(date.getDayOfWeek())) {
                Optional<WorkoutMove> away = programMoves.stream().filter(m -> m.fromDate().equals(date)).findFirst();
                if (away.isPresent()) {
                    sessions.add(new SessionDetail(away.get().id(), date.getDayOfWeek(), date, away.get().toDate(), SessionStatus.MOVED_AWAY));
                } else {
                    sessions.add(new SessionDetail(programId, date.getDayOfWeek(), date, date,
                        status(AdherenceTracker.workoutDone(week, date, programId), date, today)));
                }
            }
            for (WorkoutMove m : AdherenceTracker.movedInto(date, programMoves)) {
                sessions.add(new SessionDetail(m.id(), m.programDay(), m.fromDate(), date,
                    status(AdherenceTracker.workoutDone(week, date, m.id()), date, today)));
            }
            done += (int) sessions.stream().filter(s -> s.status() == SessionStatus.DONE).count();

            List<PlannedDose> doses = AdherenceTracker.dosesFor(schedule, date, programMoves);
            int dosesDone = (int) doses.stream().filter(d -> week.stream().anyMatch(c -> c.kind() == CheckInKind.DOSE
                && c.date().equals(date) && c.refId().equals(d.id()))).count();
            int logs = (int) allLogs.stream().filter(l -> l.date().equals(date)).count();
            weekLogs += logs;
            days.add(new DayDetail(date, sessions, doses.size(), dosesDone, logs));
        }

        WeeklyAdherence adherence = AdherenceTracker.weekly(monday, schedule, programMoves, week, today);
        return new WeekDetail(monday, monday.equals(thisMonday), adherence, schedule.trainingDays().size(),
            done, weekLogs, records(allLogs, monday, sunday), days);
    }

    private static SessionStatus status(boolean done, LocalDate date, LocalDate today) {
        if (done) return SessionStatus.DONE;
        if (date.isAfter(today)) return SessionStatus.FUTURE;
        if (date.equals(today)) return SessionStatus.TODAY;
        return WorkoutMove.weekOf(date).equals(WorkoutMove.weekOf(today)) ? SessionStatus.PENDING : SessionStatus.MISSED;
    }

    /** Registros de la semana que superaron el mejor peso anterior del mismo ejercicio. */
    static int records(List<WeightLog> logs, LocalDate from, LocalDate to) {
        List<WeightLog> sorted = new ArrayList<>(logs);
        sorted.sort(Comparator.comparing(WeightLog::date));
        Map<String, BigDecimal> best = new HashMap<>();
        int count = 0;
        for (WeightLog l : sorted) {
            BigDecimal prev = best.get(l.exerciseKey());
            boolean inWeek = !l.date().isBefore(from) && !l.date().isAfter(to);
            if (inWeek && prev != null && l.weightKg().compareTo(prev) > 0) {
                count++;
            }
            if (prev == null || l.weightKg().compareTo(prev) > 0) {
                best.put(l.exerciseKey(), l.weightKg());
            }
        }
        return count;
    }
}
