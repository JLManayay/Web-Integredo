package com.fitsync.application.tracking;

import java.time.LocalDate;
import java.util.UUID;

/** Pasar el entreno de un día (from) a otro día de la misma semana (to). */
public record MoveWorkoutCommand(UUID userId, UUID programId, UUID planId, LocalDate from, LocalDate to) {
}
