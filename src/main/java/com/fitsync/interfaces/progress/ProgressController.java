package com.fitsync.interfaces.progress;

import com.fitsync.application.identity.AccessGuard;
import com.fitsync.application.identity.CurrentUser;
import com.fitsync.application.progress.*;
import com.fitsync.domain.progress.ExerciseProgress;
import com.fitsync.domain.progress.WeightLog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Pesos registrados por ejercicio y su evolución. */
@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final WeightCommandHandler commands;
    private final WeightQueryHandler queries;
    private final AccessGuard guard;

    public ProgressController(WeightCommandHandler commands, WeightQueryHandler queries, AccessGuard guard) {
        this.commands = commands;
        this.queries = queries;
        this.guard = guard;
    }

    public record WeightRequest(
        UUID userId,
        @NotBlank @Size(max = 120) String exerciseName,
        @NotNull LocalDate date,
        @NotNull @DecimalMin("0") @DecimalMax("500") BigDecimal weightKg,
        @Min(1) @Max(20) int sets,
        @Min(1) @Max(100) int reps,
        @Size(max = 200) String note
    ) {}

    public record WeightResponse(UUID id, String exerciseName, LocalDate date, BigDecimal weightKg,
                                 int sets, int reps, String note, BigDecimal estimatedOneRepMax, BigDecimal volume) {
        static WeightResponse from(WeightLog l) {
            return new WeightResponse(l.id(), l.exerciseName(), l.date(), l.weightKg(), l.sets(), l.reps(),
                l.note(), l.estimatedOneRepMax(), l.volume());
        }
    }

    public record HistoryResponse(ExerciseProgress summary, List<WeightResponse> entries) {}

    @GetMapping("/exercises")
    public List<ExerciseProgress> exercises(CurrentUser me, @RequestParam(required = false) UUID userId) {
        return queries.summaries(guard.resolveOwner(me, userId));
    }

    @GetMapping("/logs/by-date")
    public List<WeightResponse> onDate(CurrentUser me, @RequestParam LocalDate date,
                                       @RequestParam(required = false) UUID userId) {
        return queries.onDate(guard.resolveOwner(me, userId), date).stream().map(WeightResponse::from).toList();
    }

    @GetMapping("/logs")
    public HistoryResponse history(CurrentUser me, @RequestParam String exercise,
                                   @RequestParam(required = false) UUID userId) {
        List<WeightLog> logs = queries.history(guard.resolveOwner(me, userId), exercise);
        return new HistoryResponse(logs.isEmpty() ? null : ExerciseProgress.of(logs),
            logs.stream().map(WeightResponse::from).toList());
    }

    @PostMapping("/logs")
    @ResponseStatus(HttpStatus.CREATED)
    public WeightResponse record(CurrentUser me, @Valid @RequestBody WeightRequest r) {
        UUID owner = guard.resolveOwner(me, r.userId());
        return WeightResponse.from(commands.handle(new RecordWeightCommand(
            owner, r.exerciseName(), r.date(), r.weightKg(), r.sets(), r.reps(), r.note())));
    }

    @PutMapping("/logs/{id}")
    public WeightResponse update(CurrentUser me, @PathVariable UUID id, @Valid @RequestBody WeightRequest r) {
        guard.ensureCanAccess(me, commands.find(id).userId());
        return WeightResponse.from(commands.handle(new UpdateWeightCommand(
            id, r.exerciseName(), r.date(), r.weightKg(), r.sets(), r.reps(), r.note())));
    }

    @DeleteMapping("/logs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(CurrentUser me, @PathVariable UUID id) {
        guard.ensureCanAccess(me, commands.find(id).userId());
        commands.delete(id);
    }
}
