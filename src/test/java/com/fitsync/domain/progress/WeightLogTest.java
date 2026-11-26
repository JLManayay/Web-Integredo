package com.fitsync.domain.progress;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// registro de pesos y cálculo de la evolución
class WeightLogTest {

    private static final UUID USER = UUID.randomUUID();
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 26);

    private WeightLog log(String exercise, LocalDate date, String kg, int reps) {
        return WeightLog.record(USER, exercise, date, new BigDecimal(kg), 3, reps, null, TODAY);
    }

    @Test
    @DisplayName("guarda el peso con dos decimales y limpia el nombre")
    void recordsWeight() {
        WeightLog l = log("  Press banca ", TODAY, "60.5", 8);
        assertThat(l.exerciseName()).isEqualTo("Press banca");
        assertThat(l.weightKg()).isEqualByComparingTo("60.50");
        assertThat(l.volume()).isEqualByComparingTo("1452.0");
    }

    @Test
    @DisplayName("rechaza fechas futuras y valores fuera de rango")
    void validatesValues() {
        assertThatThrownBy(() -> log("Press banca", TODAY.plusDays(1), "60", 8)).isInstanceOf(InvalidWeightLogException.class);
        assertThatThrownBy(() -> log("Press banca", TODAY, "-1", 8)).isInstanceOf(InvalidWeightLogException.class);
        assertThatThrownBy(() -> log("Press banca", TODAY, "501", 8)).isInstanceOf(InvalidWeightLogException.class);
        assertThatThrownBy(() -> log("Press banca", TODAY, "60", 0)).isInstanceOf(InvalidWeightLogException.class);
        assertThatThrownBy(() -> log(" ", TODAY, "60", 8)).isInstanceOf(InvalidWeightLogException.class);
    }

    @Test
    @DisplayName("se puede corregir cualquier dato y si falla no cambia nada")
    void changeIsAllOrNothing() {
        WeightLog l = log("Press banca", TODAY, "60", 8);
        l.change("Press banca", TODAY.minusDays(1), new BigDecimal("62.5"), 4, 6, "subí", TODAY);
        assertThat(l.weightKg()).isEqualByComparingTo("62.5");
        assertThat(l.sets()).isEqualTo(4);
        assertThat(l.note()).isEqualTo("subí");

        assertThatThrownBy(() -> l.change("Press banca", TODAY, new BigDecimal("70"), 4, 200, null, TODAY))
            .isInstanceOf(InvalidWeightLogException.class);
        assertThat(l.weightKg()).isEqualByComparingTo("62.5");
    }

    @Test
    @DisplayName("1RM estimado con Epley")
    void oneRepMax() {
        assertThat(log("Sentadilla", TODAY, "100", 10).estimatedOneRepMax()).isEqualByComparingTo("133.3");
    }

    @Test
    @DisplayName("la evolución toma el mejor peso de cada día y compara el primero con el último")
    void progressSummary() {
        ExerciseProgress p = ExerciseProgress.of(List.of(
            log("Press banca", TODAY.minusDays(14), "55", 8),
            log("Press banca", TODAY.minusDays(7), "60", 8),
            log("press banca", TODAY.minusDays(7), "57.5", 10),
            log("Press banca", TODAY, "57.5", 8)));
        assertThat(p.entries()).isEqualTo(4);
        assertThat(p.points()).hasSize(3);
        assertThat(p.points().get(1).weightKg()).isEqualByComparingTo("60");
        assertThat(p.bestKg()).isEqualByComparingTo("60");
        assertThat(p.bestDate()).isEqualTo(TODAY.minusDays(7));
        assertThat(p.lastKg()).isEqualByComparingTo("57.5");
        assertThat(p.changeKg()).isEqualByComparingTo("2.5");
    }
}
