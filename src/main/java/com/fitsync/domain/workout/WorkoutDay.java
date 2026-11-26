package com.fitsync.domain.workout;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class WorkoutDay {

    private final UUID id;
    private DayOfWeek dayOfWeek;
    private final List<Exercise> exercises = new ArrayList<>();

    WorkoutDay(UUID id, DayOfWeek dayOfWeek) {
        this.id = Objects.requireNonNull(id);
        this.dayOfWeek = Objects.requireNonNull(dayOfWeek);
    }

    void addExercise(Exercise exercise) {
        this.exercises.add(exercise);
    }

    // el agregado ya revisó que el día destino esté libre
    void moveTo(DayOfWeek newDay) {
        this.dayOfWeek = Objects.requireNonNull(newDay);
    }

    Optional<Exercise> findExercise(UUID exerciseId) {
        return exercises.stream().filter(e -> e.id().equals(exerciseId)).findFirst();
    }

    void replaceExercise(Exercise updated) {
        for (int i = 0; i < exercises.size(); i++) {
            if (exercises.get(i).id().equals(updated.id())) {
                exercises.set(i, updated);
                return;
            }
        }
    }

    void removeExercise(UUID exerciseId) {
        exercises.removeIf(e -> e.id().equals(exerciseId));
    }

    public Exercise reconstructExercise(UUID exerciseId, String name, MuscleGroup muscleGroup,
                                         Reps reps, RestPeriod rest) {
        Exercise exercise = new Exercise(exerciseId, name, muscleGroup, reps, rest);
        this.exercises.add(exercise);
        return exercise;
    }

    public UUID id() {
        return id;
    }

    public DayOfWeek dayOfWeek() {
        return dayOfWeek;
    }

    public List<Exercise> exercises() {
        return Collections.unmodifiableList(exercises);
    }
}
