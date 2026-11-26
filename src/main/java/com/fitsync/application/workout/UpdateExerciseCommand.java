package com.fitsync.application.workout;

import java.time.DayOfWeek;
import java.util.UUID;

public record UpdateExerciseCommand(
    UUID workoutProgramId,
    UUID exerciseId,
    DayOfWeek dayOfWeek,
    String exerciseName,
    String muscleGroup,
    int sets,
    int repsPerSet,
    long restSeconds
) {
}
