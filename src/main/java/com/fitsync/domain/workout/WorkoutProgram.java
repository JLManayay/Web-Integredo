package com.fitsync.domain.workout;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class WorkoutProgram {

    /** Máximo de días de entrenamiento por semana: debe quedar al menos un día de descanso. */
    private static final int MAX_TRAINING_DAYS_PER_WEEK = 6;

    private final UUID id;
    private final UUID userId;
    private String name;
    private SplitType splitType;
    private final List<WorkoutDay> days = new ArrayList<>();
    private boolean published = false;

    private WorkoutProgram(UUID id, UUID userId, String name, SplitType splitType) {
        this.id = Objects.requireNonNull(id);
        this.userId = Objects.requireNonNull(userId);
        this.name = requireName(name);
        this.splitType = Objects.requireNonNull(splitType);
    }

    /** Factory method: forma explícita y expresiva de crear el agregado */
    public static WorkoutProgram create(UUID userId, String name, SplitType splitType) {
        return new WorkoutProgram(UUID.randomUUID(), userId, name, splitType);
    }

    public static WorkoutProgram reconstruct(UUID id, UUID userId, String name,
                                              SplitType splitType, boolean published) {
        WorkoutProgram program = new WorkoutProgram(id, userId, name, splitType);
        program.published = published;
        return program;
    }

    /** Agrega un nuevo día de entrenamiento al programa */
    public WorkoutDay addDay(DayOfWeek dayOfWeek) {
        boolean alreadyExists = days.stream().anyMatch(d -> d.dayOfWeek() == dayOfWeek);
        if (alreadyExists) {
            throw new InvalidWorkoutScheduleException(
                "Ya existe un día de entrenamiento programado para " + dayOfWeek + "."
            );
        }
        if (days.size() >= MAX_TRAINING_DAYS_PER_WEEK) {
            throw new InvalidWorkoutScheduleException(
                "Un programa no puede tener más de 6 días de entrenamiento; debe quedar al menos un día de descanso."
            );
        }
        WorkoutDay day = new WorkoutDay(UUID.randomUUID(), dayOfWeek);
        days.add(day);
        return day;
    }

    /** Agrega un ejercicio a un día ya existente del programa  */
    public void addExercise(DayOfWeek dayOfWeek, String exerciseName,
                             MuscleGroup muscleGroup, Reps reps, RestPeriod rest) {
        WorkoutDay day = findDayOrThrow(dayOfWeek);
        validateOverlap(day, exerciseName);
        Exercise exercise = new Exercise(UUID.randomUUID(), exerciseName, muscleGroup, reps, rest);
        day.addExercise(exercise);
    }

    // ---- Edición ----

    public void rename(String newName, SplitType newSplit) {
        this.name = requireName(newName);
        this.splitType = Objects.requireNonNull(newSplit, "La división es obligatoria.");
    }

    /** Pasa todo lo de un día a otro día libre de la semana. */
    public void moveDay(DayOfWeek from, DayOfWeek to) {
        WorkoutDay day = findDayOrThrow(from);
        if (from == to) {
            return;
        }
        if (days.stream().anyMatch(d -> d.dayOfWeek() == to)) {
            throw new InvalidWorkoutScheduleException(
                "Ya existe un día de entrenamiento programado para " + to + "."
            );
        }
        day.moveTo(to);
    }

    public void removeDay(DayOfWeek dayOfWeek) {
        WorkoutDay day = findDayOrThrow(dayOfWeek);
        long left = totalExercises() - day.exercises().size();
        keepPublishedWithContent(left);
        days.remove(day);
    }

    /**
     * Cambia cualquier dato de un ejercicio, incluso el día en que se hace.
     * Mantiene el mismo id para no perder la referencia.
     */
    public void updateExercise(UUID exerciseId, DayOfWeek targetDay, String exerciseName,
                               MuscleGroup muscleGroup, Reps reps, RestPeriod rest) {
        WorkoutDay current = dayOfExercise(exerciseId);
        WorkoutDay target = findDayOrThrow(targetDay);
        boolean duplicated = target.exercises().stream()
            .anyMatch(e -> !e.id().equals(exerciseId) && e.name().equalsIgnoreCase(exerciseName == null ? "" : exerciseName.trim()));
        if (duplicated) {
            throw new InvalidWorkoutScheduleException(
                "El ejercicio \"" + exerciseName.trim() + "\" ya está registrado el " + target.dayOfWeek() + "."
            );
        }
        Exercise updated = new Exercise(exerciseId, exerciseName, muscleGroup, reps, rest);
        if (current == target) {
            current.replaceExercise(updated);
        } else {
            current.removeExercise(exerciseId);
            target.addExercise(updated);
        }
    }

    public void removeExercise(UUID exerciseId) {
        WorkoutDay day = dayOfExercise(exerciseId);
        keepPublishedWithContent(totalExercises() - 1);
        day.removeExercise(exerciseId);
    }

    /** Vuelve a borrador, por ejemplo para rehacer el programa desde cero. */
    public void unpublish() {
        this.published = false;
    }

    // un programa publicado no puede quedarse sin ejercicios (se revisa antes de borrar)
    private void keepPublishedWithContent(long exercisesLeft) {
        if (published && exercisesLeft == 0) {
            throw new InvalidWorkoutScheduleException(
                "Un programa publicado debe tener al menos un ejercicio. Pásalo a borrador si quieres vaciarlo."
            );
        }
    }

    private long totalExercises() {
        return days.stream().mapToLong(d -> d.exercises().size()).sum();
    }

    private WorkoutDay dayOfExercise(UUID exerciseId) {
        return days.stream()
            .filter(d -> d.findExercise(exerciseId).isPresent())
            .findFirst()
            .orElseThrow(() -> new InvalidWorkoutScheduleException("Ese ejercicio no existe en el programa."));
    }

    public WorkoutDay reconstructDay(UUID dayId, DayOfWeek dayOfWeek) {
        WorkoutDay day = new WorkoutDay(dayId, dayOfWeek);
        days.add(day);
        return day;
    }

    private void validateOverlap(WorkoutDay day, String exerciseName) {
        boolean duplicated = day.exercises().stream()
            .anyMatch(e -> e.name().equalsIgnoreCase(exerciseName));
        if (duplicated) {
            throw new InvalidWorkoutScheduleException(
                "El ejercicio \"" + exerciseName + "\" ya está registrado el " + day.dayOfWeek() + "."
            );
        }
    }

    private WorkoutDay findDayOrThrow(DayOfWeek dayOfWeek) {
        return days.stream()
            .filter(d -> d.dayOfWeek() == dayOfWeek)
            .findFirst()
            .orElseThrow(() -> new InvalidWorkoutScheduleException(
                "No existe un día programado para " + dayOfWeek + "; agréguelo primero con addDay()."
            ));
    }

    public void publish() {
        boolean hasContent = days.stream().anyMatch(d -> !d.exercises().isEmpty());
        if (!hasContent) {
            throw new InvalidWorkoutScheduleException(
                "No se puede publicar un programa sin ejercicios registrados."
            );
        }
        this.published = true;
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El programa debe tener un nombre.");
        }
        return name.trim();
    }

    // Getters

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public String name() {
        return name;
    }

    public SplitType splitType() {
        return splitType;
    }

    public boolean isPublished() {
        return published;
    }

    public List<WorkoutDay> days() {
        return Collections.unmodifiableList(days);
    }
}
