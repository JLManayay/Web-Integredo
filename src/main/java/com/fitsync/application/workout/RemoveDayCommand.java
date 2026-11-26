package com.fitsync.application.workout;

import java.time.DayOfWeek;
import java.util.UUID;

public record RemoveDayCommand(UUID workoutProgramId, DayOfWeek dayOfWeek) {
}
