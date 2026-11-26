package com.fitsync.domain.progress;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Registro de lo que se levantó en un ejercicio un día: peso, series y repeticiones.
 * Se guarda por nombre de ejercicio para que la evolución siga aunque cambie la rutina.
 */
public final class WeightLog {

    static final BigDecimal MAX_KG = new BigDecimal("500");
    private static final LocalDate FIRST_DATE = LocalDate.of(2000, 1, 1);

    private final UUID id;
    private final UUID userId;
    private String exerciseName;
    private LocalDate date;
    private BigDecimal weightKg;
    private int sets;
    private int reps;
    private String note;

    private WeightLog(UUID id, UUID userId) {
        this.id = Objects.requireNonNull(id);
        this.userId = Objects.requireNonNull(userId);
    }

    public static WeightLog record(UUID userId, String exerciseName, LocalDate date, BigDecimal weightKg,
                                   int sets, int reps, String note, LocalDate today) {
        WeightLog log = new WeightLog(UUID.randomUUID(), userId);
        log.change(exerciseName, date, weightKg, sets, reps, note, today);
        return log;
    }

    public static WeightLog reconstruct(UUID id, UUID userId, String exerciseName, LocalDate date,
                                        BigDecimal weightKg, int sets, int reps, String note) {
        WeightLog log = new WeightLog(id, userId);
        log.exerciseName = exerciseName;
        log.date = date;
        log.weightKg = weightKg;
        log.sets = sets;
        log.reps = reps;
        log.note = note;
        return log;
    }

    /** Corrige cualquier dato del registro; valida todo antes de cambiar nada. */
    public void change(String exerciseName, LocalDate date, BigDecimal weightKg,
                       int sets, int reps, String note, LocalDate today) {
        if (exerciseName == null || exerciseName.isBlank()) {
            throw new InvalidWeightLogException("Indica el ejercicio.");
        }
        if (exerciseName.trim().length() > 120) {
            throw new InvalidWeightLogException("El nombre del ejercicio es demasiado largo.");
        }
        if (date == null || date.isAfter(today)) {
            throw new InvalidWeightLogException("No puedes registrar un peso en una fecha que todavía no llega.");
        }
        if (date.isBefore(FIRST_DATE)) {
            throw new InvalidWeightLogException("Revisa la fecha del registro.");
        }
        if (weightKg == null || weightKg.signum() < 0 || weightKg.compareTo(MAX_KG) > 0) {
            throw new InvalidWeightLogException("El peso debe estar entre 0 y 500 kg (0 = peso corporal).");
        }
        if (sets < 1 || sets > 20) {
            throw new InvalidWeightLogException("Las series deben estar entre 1 y 20.");
        }
        if (reps < 1 || reps > 100) {
            throw new InvalidWeightLogException("Las repeticiones deben estar entre 1 y 100.");
        }
        String cleanNote = note == null || note.isBlank() ? null : note.trim();
        if (cleanNote != null && cleanNote.length() > 200) {
            throw new InvalidWeightLogException("La nota puede tener hasta 200 caracteres.");
        }
        this.exerciseName = exerciseName.trim();
        this.date = date;
        this.weightKg = weightKg.setScale(2, RoundingMode.HALF_UP);
        this.sets = sets;
        this.reps = reps;
        this.note = cleanNote;
    }

    /** 1RM estimado con la fórmula de Epley: peso × (1 + reps / 30). */
    public BigDecimal estimatedOneRepMax() {
        BigDecimal factor = BigDecimal.ONE.add(BigDecimal.valueOf(reps).divide(BigDecimal.valueOf(30), 4, RoundingMode.HALF_UP));
        return weightKg.multiply(factor).setScale(1, RoundingMode.HALF_UP);
    }

    /** Volumen de la sesión: series × reps × peso. */
    public BigDecimal volume() {
        return weightKg.multiply(BigDecimal.valueOf((long) sets * reps)).setScale(1, RoundingMode.HALF_UP);
    }

    /** Clave para agrupar el mismo ejercicio sin importar mayúsculas. */
    public String exerciseKey() {
        return exerciseName.toLowerCase();
    }

    public UUID id() { return id; }
    public UUID userId() { return userId; }
    public String exerciseName() { return exerciseName; }
    public LocalDate date() { return date; }
    public BigDecimal weightKg() { return weightKg; }
    public int sets() { return sets; }
    public int reps() { return reps; }
    public String note() { return note; }
}
