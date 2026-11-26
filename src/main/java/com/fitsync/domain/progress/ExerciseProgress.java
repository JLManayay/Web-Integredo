package com.fitsync.domain.progress;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Resumen de la evolución de un ejercicio: récord, último peso y cuánto cambió desde el primer registro.
 * Por fecha se toma el mayor peso del día, que es lo que se dibuja en la gráfica.
 */
public record ExerciseProgress(
    String exerciseName,
    int entries,
    BigDecimal firstKg,
    BigDecimal lastKg,
    LocalDate lastDate,
    BigDecimal bestKg,
    LocalDate bestDate,
    BigDecimal changeKg,
    BigDecimal bestEstimatedOneRepMax,
    List<Point> points
) {

    public record Point(LocalDate date, BigDecimal weightKg) {}

    public static ExerciseProgress of(List<WeightLog> logs) {
        if (logs.isEmpty()) {
            throw new IllegalArgumentException("Se necesita al menos un registro.");
        }
        List<WeightLog> sorted = new ArrayList<>(logs);
        sorted.sort(Comparator.comparing(WeightLog::date));

        Map<LocalDate, BigDecimal> perDay = new LinkedHashMap<>();
        for (WeightLog l : sorted) {
            perDay.merge(l.date(), l.weightKg(), BigDecimal::max);
        }
        List<Point> points = perDay.entrySet().stream().map(e -> new Point(e.getKey(), e.getValue())).toList();

        WeightLog best = sorted.stream()
            .max(Comparator.comparing(WeightLog::weightKg).thenComparing(WeightLog::date))
            .orElseThrow();
        BigDecimal best1rm = sorted.stream().map(WeightLog::estimatedOneRepMax).max(BigDecimal::compareTo).orElseThrow();
        Point first = points.get(0);
        Point last = points.get(points.size() - 1);

        return new ExerciseProgress(
            sorted.get(sorted.size() - 1).exerciseName(), sorted.size(),
            first.weightKg(), last.weightKg(), last.date(),
            best.weightKg(), best.date(),
            last.weightKg().subtract(first.weightKg()),
            best1rm, points
        );
    }
}
