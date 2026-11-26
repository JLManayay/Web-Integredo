package com.fitsync.application.progress;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RecordWeightCommand(UUID userId, String exerciseName, LocalDate date,
                                  BigDecimal weightKg, int sets, int reps, String note) {
}
