package com.fitsync.application.workout;

import java.util.UUID;

public record RemoveExerciseCommand(UUID workoutProgramId, UUID exerciseId) {
}
