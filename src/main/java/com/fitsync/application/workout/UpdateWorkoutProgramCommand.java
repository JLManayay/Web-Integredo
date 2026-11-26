package com.fitsync.application.workout;

import com.fitsync.domain.workout.SplitType;

import java.util.UUID;

public record UpdateWorkoutProgramCommand(UUID workoutProgramId, String name, SplitType splitType) {
}
