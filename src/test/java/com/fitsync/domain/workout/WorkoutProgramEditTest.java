package com.fitsync.domain.workout;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// edición y eliminación dentro del programa
class WorkoutProgramEditTest {

    private WorkoutProgram program;

    @BeforeEach
    void setUp() {
        program = WorkoutProgram.create(UUID.randomUUID(), "Torso/Pierna", SplitType.UPPER_LOWER);
        program.addDay(DayOfWeek.MONDAY);
        program.addDay(DayOfWeek.TUESDAY);
        program.addExercise(DayOfWeek.MONDAY, "Press banca", MuscleGroup.of("Pecho"), Reps.of(3, 8), RestPeriod.ofSeconds(120));
        program.addExercise(DayOfWeek.MONDAY, "Remo", MuscleGroup.of("Espalda"), Reps.of(3, 10), RestPeriod.ofSeconds(90));
        program.addExercise(DayOfWeek.TUESDAY, "Sentadilla", MuscleGroup.of("Piernas"), Reps.of(3, 8), RestPeriod.ofSeconds(120));
    }

    private UUID idOf(String name) {
        return program.days().stream().flatMap(d -> d.exercises().stream())
            .filter(e -> e.name().equals(name)).findFirst().orElseThrow().id();
    }

    @Test
    @DisplayName("se puede cambiar el nombre y la división del programa")
    void renameProgram() {
        program.rename("  Rutina nueva ", SplitType.FULL_BODY);
        assertThat(program.name()).isEqualTo("Rutina nueva");
        assertThat(program.splitType()).isEqualTo(SplitType.FULL_BODY);
        assertThatThrownBy(() -> program.rename(" ", SplitType.FULL_BODY)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("editar un ejercicio cambia todos sus datos y conserva su id")
    void updateExerciseKeepsId() {
        UUID id = idOf("Press banca");
        program.updateExercise(id, DayOfWeek.MONDAY, "Press banca inclinado", MuscleGroup.of("Pecho"), Reps.of(4, 6), RestPeriod.ofSeconds(150));
        Exercise e = program.days().get(0).exercises().get(0);
        assertThat(e.id()).isEqualTo(id);
        assertThat(e.name()).isEqualTo("Press banca inclinado");
        assertThat(e.reps().sets()).isEqualTo(4);
        assertThat(e.rest().seconds()).isEqualTo(150);
    }

    @Test
    @DisplayName("un ejercicio se puede pasar a otro día")
    void moveExerciseToAnotherDay() {
        UUID id = idOf("Remo");
        program.updateExercise(id, DayOfWeek.TUESDAY, "Remo", MuscleGroup.of("Espalda"), Reps.of(3, 10), RestPeriod.ofSeconds(90));
        assertThat(program.days().get(0).exercises()).extracting(Exercise::name).containsExactly("Press banca");
        assertThat(program.days().get(1).exercises()).extracting(Exercise::name).contains("Remo");
    }

    @Test
    @DisplayName("al editar no se puede repetir un ejercicio que ya está ese día")
    void updateRejectsDuplicate() {
        assertThatThrownBy(() -> program.updateExercise(idOf("Remo"), DayOfWeek.MONDAY, "press BANCA",
            MuscleGroup.of("Pecho"), Reps.of(3, 8), RestPeriod.ofSeconds(90)))
            .isInstanceOf(InvalidWorkoutScheduleException.class);
    }

    @Test
    @DisplayName("un día se mueve solo a otro día libre")
    void moveDay() {
        program.moveDay(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY);
        assertThat(program.days()).extracting(WorkoutDay::dayOfWeek).containsExactly(DayOfWeek.MONDAY, DayOfWeek.THURSDAY);
        assertThatThrownBy(() -> program.moveDay(DayOfWeek.THURSDAY, DayOfWeek.MONDAY))
            .isInstanceOf(InvalidWorkoutScheduleException.class);
    }

    @Test
    @DisplayName("se pueden eliminar ejercicios y días")
    void removeExerciseAndDay() {
        program.removeExercise(idOf("Remo"));
        program.removeDay(DayOfWeek.TUESDAY);
        assertThat(program.days()).hasSize(1);
        assertThat(program.days().get(0).exercises()).extracting(Exercise::name).containsExactly("Press banca");
    }

    @Test
    @DisplayName("un programa publicado no puede quedarse sin ejercicios")
    void publishedKeepsContent() {
        program.removeDay(DayOfWeek.TUESDAY);
        program.removeExercise(idOf("Remo"));
        program.publish();
        UUID last = idOf("Press banca");
        assertThatThrownBy(() -> program.removeExercise(last)).isInstanceOf(InvalidWorkoutScheduleException.class);
        assertThatThrownBy(() -> program.removeDay(DayOfWeek.MONDAY)).isInstanceOf(InvalidWorkoutScheduleException.class);
        // nada cambió tras el error
        assertThat(program.days().get(0).exercises()).hasSize(1);

        program.unpublish();
        program.removeExercise(last);
        assertThat(program.isPublished()).isFalse();
    }
}
