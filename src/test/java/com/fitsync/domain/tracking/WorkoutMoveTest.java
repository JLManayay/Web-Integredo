package com.fitsync.domain.tracking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// mover un entreno pendiente a otro día de la misma semana
class WorkoutMoveTest {

    private final UUID programId = UUID.randomUUID();
    private final PlannedDose whey = new PlannedDose(UUID.randomUUID(), "Whey", 30, LocalTime.of(19, 0), true);
    // se entrena lunes y martes
    private final WeekSchedule schedule = new WeekSchedule(programId, Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), List.of(whey));
    private final LocalDate monday = LocalDate.of(2026, 11, 30);
    private final LocalDate tuesday = monday.plusDays(1);
    private final LocalDate wednesday = monday.plusDays(2);

    private WorkoutMove move(LocalDate from, LocalDate to, LocalDate today) {
        return WorkoutMove.plan(null, schedule, from, to, today, false, List.of());
    }

    @Test
    @DisplayName("el lunes perdido se pasa al miércoles: el lunes ya no lo espera y el miércoles sí")
    void moveChangesOnlyThoseDays() {
        WorkoutMove m = move(monday, wednesday, tuesday);
        List<WorkoutMove> moves = List.of(m);
        assertThat(AdherenceTracker.workoutsOn(schedule, monday, moves)).isZero();
        assertThat(AdherenceTracker.workoutsOn(schedule, tuesday, moves)).isEqualTo(1);
        assertThat(AdherenceTracker.workoutsOn(schedule, wednesday, moves)).isEqualTo(1);
        // la whey post-entreno se mueve con el entreno
        assertThat(AdherenceTracker.dosesFor(schedule, monday, moves)).isEmpty();
        assertThat(AdherenceTracker.dosesFor(schedule, wednesday, moves)).containsExactly(whey);
    }

    @Test
    @DisplayName("si se mueve a un día que ya tiene entreno, ese día cuenta los dos")
    void moveOntoTrainingDay() {
        WorkoutMove m = move(monday, tuesday, tuesday);
        assertThat(AdherenceTracker.workoutsOn(schedule, tuesday, List.of(m))).isEqualTo(2);
    }

    @Test
    @DisplayName("el entreno movido se marca con el id del cambio y cuenta en la adherencia")
    void movedWorkoutCountsWhenDone() {
        WorkoutMove m = move(monday, wednesday, wednesday);
        List<CheckIn> done = List.of(new CheckIn(UUID.randomUUID(), null, wednesday, CheckInKind.WORKOUT, m.id()));
        AdherenceTracker.ensureCanCheckIn(schedule, List.of(m), wednesday, CheckInKind.WORKOUT, m.id(), wednesday);
        WeeklyAdherence w = AdherenceTracker.weekly(monday, schedule, List.of(m), done, wednesday);
        // lunes: nada; martes: entreno + whey; miércoles: entreno movido + whey
        assertThat(w.expected()).isEqualTo(4);
        assertThat(w.done()).isEqualTo(1);
        assertThatThrownBy(() -> AdherenceTracker.ensureCanCheckIn(schedule, List.of(m), monday,
            CheckInKind.WORKOUT, programId, wednesday)).hasMessageContaining("se movió");
    }

    @Test
    @DisplayName("solo dentro de la misma semana, a un día distinto que no haya pasado")
    void moveRules() {
        assertThatThrownBy(() -> move(monday, monday.plusDays(7), tuesday)).hasMessageContaining("misma semana");
        assertThatThrownBy(() -> move(monday, monday, monday)).hasMessageContaining("distinto");
        assertThatThrownBy(() -> move(monday, tuesday, wednesday)).hasMessageContaining("ya pasó");
        assertThatThrownBy(() -> move(wednesday, monday.plusDays(4), tuesday)).hasMessageContaining("no tiene un entreno");
    }

    @Test
    @DisplayName("no se mueve un entreno ya cumplido ni uno que ya se movió")
    void noMoveTwice() {
        assertThatThrownBy(() -> WorkoutMove.plan(null, schedule, monday, wednesday, tuesday, true, List.of()))
            .hasMessageContaining("ya está cumplido");
        WorkoutMove m = move(monday, wednesday, tuesday);
        assertThatThrownBy(() -> WorkoutMove.plan(null, schedule, monday, tuesday, tuesday, false, List.of(m)))
            .hasMessageContaining("ya se movió");
    }
}
