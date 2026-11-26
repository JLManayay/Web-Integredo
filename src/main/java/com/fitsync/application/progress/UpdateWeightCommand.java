package com.fitsync.application.progress;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record UpdateWeightCommand(UUID logId, String exerciseName, LocalDate date,
                                  BigDecimal weightKg, int sets, int reps, String note) {
}
