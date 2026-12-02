package com.fitsync.application.progress;

import com.fitsync.domain.progress.ExerciseProgress;
import com.fitsync.domain.progress.WeightLog;
import com.fitsync.domain.progress.WeightLogRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class WeightQueryHandler {

    private final WeightLogRepository logs;

    public WeightQueryHandler(WeightLogRepository logs) {
        this.logs = logs;
    }

    /** Un resumen por ejercicio, primero el que se registró más recientemente. */
    public List<ExerciseProgress> summaries(UUID userId) {
        Map<String, List<WeightLog>> byExercise = new LinkedHashMap<>();
        for (WeightLog l : logs.findAllByUserId(userId)) {
            byExercise.computeIfAbsent(l.exerciseKey(), k -> new ArrayList<>()).add(l);
        }
        return byExercise.values().stream()
            .map(ExerciseProgress::of)
            .sorted(Comparator.comparing(ExerciseProgress::lastDate).reversed()
                .thenComparing(ExerciseProgress::exerciseName))
            .toList();
    }

    /** Lo registrado en una fecha (para mostrar qué ejercicios de hoy ya tienen peso). */
    public List<WeightLog> onDate(UUID userId, java.time.LocalDate date) {
        return logs.findAllByUserId(userId).stream().filter(l -> l.date().equals(date)).toList();
    }

    /** Registros de un ejercicio, del más reciente al más antiguo. */
    public List<WeightLog> history(UUID userId, String exerciseName) {
        String key = exerciseName == null ? "" : exerciseName.trim().toLowerCase();
        return logs.findAllByUserId(userId).stream()
            .filter(l -> l.exerciseKey().equals(key))
            .sorted(Comparator.comparing(WeightLog::date).reversed())
            .toList();
    }
}
