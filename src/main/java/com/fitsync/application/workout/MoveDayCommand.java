package com.fitsync.application.workout;

import java.time.DayOfWeek;
import java.util.UUID;

public record MoveDayCommand(UUID workoutProgramId, DayOfWeek from, DayOfWeek to) {
}
