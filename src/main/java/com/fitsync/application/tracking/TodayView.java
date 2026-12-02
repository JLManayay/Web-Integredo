package com.fitsync.application.tracking;

import com.fitsync.domain.tracking.PlannedDose;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Lo que toca hoy: los entrenos (el propio del día y los que se movieron a hoy), las dosis con su estado
 * para los recordatorios, y los entrenos de días anteriores de la semana que quedaron pendientes.
 */
public record TodayView(LocalDate date, LocalTime now, boolean trainingDay, String programName,
                        boolean workoutDone, List<DoseStatus> doses, List<Session> sessions, List<Pending> pending) {

    public enum Status { TOMADA, PENDIENTE, ATRASADA }

    public record DoseStatus(PlannedDose dose, Status status) {
    }

    /** refId: id del programa (entreno propio del día) o id del cambio (entreno movido). */
    public record Session(UUID refId, DayOfWeek programDay, LocalDate originalDate, boolean moved, boolean done) {
    }

    public record Pending(LocalDate date, DayOfWeek programDay) {
    }
}
