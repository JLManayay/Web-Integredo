package com.fitsync.application.tracking;

import com.fitsync.domain.tracking.*;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TrackingQueryHandler {

    static final int MAX_WEEKS = 12;

    private final CheckInRepository checkIns;
    private final WorkoutMoveRepository moves;
    private final ScheduleAssembler assembler;
    private final Clock clock;

    public TrackingQueryHandler(CheckInRepository checkIns, WorkoutMoveRepository moves,
                                ScheduleAssembler assembler, Clock clock) {
        this.checkIns = checkIns;
        this.moves = moves;
        this.assembler = assembler;
        this.clock = clock;
    }

    public TodayView today(UUID userId, UUID programId, UUID planId) {
        LocalDate today = LocalDate.now(clock);
        LocalTime now = LocalTime.now(clock);
        LocalDate monday = WorkoutMove.weekOf(today);
        WeekSchedule schedule = assembler.build(userId, programId, planId);
        List<WorkoutMove> programMoves = moves.findByUserAndProgram(userId, programId);
        List<CheckIn> week = checkIns.findBetween(userId, monday, today);
        List<CheckIn> done = week.stream().filter(c -> c.date().equals(today)).toList();

        List<TodayView.Session> sessions = new ArrayList<>();
        if (AdherenceTracker.regularWorkoutOn(schedule, today, programMoves)) {
            sessions.add(new TodayView.Session(programId, today.getDayOfWeek(), today, false,
                AdherenceTracker.workoutDone(done, today, programId)));
        }
        for (WorkoutMove m : AdherenceTracker.movedInto(today, programMoves)) {
            sessions.add(new TodayView.Session(m.id(), m.programDay(), m.fromDate(), true,
                AdherenceTracker.workoutDone(done, today, m.id())));
        }

        // días anteriores de esta semana cuyo entreno no se hizo ni se movió
        List<TodayView.Pending> pending = new ArrayList<>();
        for (LocalDate d = monday; d.isBefore(today); d = d.plusDays(1)) {
            if (AdherenceTracker.regularWorkoutOn(schedule, d, programMoves)
                && !AdherenceTracker.workoutDone(week, d, programId)) {
                pending.add(new TodayView.Pending(d, d.getDayOfWeek()));
            }
        }

        List<TodayView.DoseStatus> doses = AdherenceTracker.dosesFor(schedule, today, programMoves).stream()
            .map(d -> {
                boolean taken = done.stream().anyMatch(c -> c.kind() == CheckInKind.DOSE && c.refId().equals(d.id()));
                TodayView.Status status = taken ? TodayView.Status.TOMADA
                    : d.time().isAfter(now) ? TodayView.Status.PENDIENTE : TodayView.Status.ATRASADA;
                return new TodayView.DoseStatus(d, status);
            })
            .toList();
        boolean allDone = !sessions.isEmpty() && sessions.stream().allMatch(TodayView.Session::done);
        return new TodayView(today, now.withNano(0), !sessions.isEmpty(), assembler.programName(programId),
            allDone, doses, sessions, pending);
    }

    /** Semana actual y las anteriores. Con el plan Gratis solo se devuelve la semana actual. */
    public HistoryView history(UUID userId, UUID programId, UUID planId, int weeks, boolean pro) {
        int count = pro ? Math.max(1, Math.min(weeks, MAX_WEEKS)) : 1;
        LocalDate today = LocalDate.now(clock);
        LocalDate thisMonday = WorkoutMove.weekOf(today);
        LocalDate from = thisMonday.minusWeeks(count - 1L);
        WeekSchedule schedule = assembler.build(userId, programId, planId);
        List<WorkoutMove> programMoves = moves.findByUserAndProgram(userId, programId);
        List<CheckIn> all = checkIns.findBetween(userId, from, today);
        List<WeeklyAdherence> result = new ArrayList<>();
        for (int i = count - 1; i >= 0; i--) {
            result.add(AdherenceTracker.weekly(thisMonday.minusWeeks(i), schedule, programMoves, all, today));
        }
        return new HistoryView(!pro, result);
    }

    public WeeklyAdherence currentWeek(UUID userId, UUID programId, UUID planId) {
        return history(userId, programId, planId, 1, false).weeks().get(0);
    }
}
