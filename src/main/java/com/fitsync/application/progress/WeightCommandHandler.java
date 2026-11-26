package com.fitsync.application.progress;

import com.fitsync.domain.progress.InvalidWeightLogException;
import com.fitsync.domain.progress.WeightLog;
import com.fitsync.domain.progress.WeightLogRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class WeightCommandHandler {

    private final WeightLogRepository logs;
    private final Clock clock;

    public WeightCommandHandler(WeightLogRepository logs, Clock clock) {
        this.logs = logs;
        this.clock = clock;
    }

    public WeightLog handle(RecordWeightCommand c) {
        WeightLog log = WeightLog.record(c.userId(), c.exerciseName(), c.date(), c.weightKg(),
            c.sets(), c.reps(), c.note(), LocalDate.now(clock));
        return logs.save(log);
    }

    public WeightLog handle(UpdateWeightCommand c) {
        WeightLog log = find(c.logId());
        log.change(c.exerciseName(), c.date(), c.weightKg(), c.sets(), c.reps(), c.note(), LocalDate.now(clock));
        return logs.save(log);
    }

    public void delete(UUID logId) {
        logs.delete(find(logId));
    }

    public WeightLog find(UUID logId) {
        return logs.findById(logId).orElseThrow(() -> new InvalidWeightLogException("Ese registro de peso no existe."));
    }
}
