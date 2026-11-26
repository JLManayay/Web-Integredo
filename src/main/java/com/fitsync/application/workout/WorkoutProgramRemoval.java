package com.fitsync.application.workout;

import com.fitsync.domain.supplement.SupplementPlan;
import com.fitsync.domain.supplement.SupplementRepository;
import com.fitsync.domain.workout.InvalidWorkoutScheduleException;
import com.fitsync.domain.workout.WorkoutProgram;
import com.fitsync.domain.workout.WorkoutRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Eliminar un programa toca dos contextos: los planes de suplementación vinculados
 * no se borran, solo se desvinculan, y luego se elimina el programa con sus días y ejercicios.
 */
@Service
public class WorkoutProgramRemoval {

    private final WorkoutRepository workouts;
    private final SupplementRepository supplements;

    public WorkoutProgramRemoval(WorkoutRepository workouts, SupplementRepository supplements) {
        this.workouts = workouts;
        this.supplements = supplements;
    }

    @Transactional
    public void handle(DeleteWorkoutProgramCommand command) {
        WorkoutProgram program = workouts.findById(command.workoutProgramId())
            .orElseThrow(() -> new InvalidWorkoutScheduleException(
                "No existe un programa de entrenamiento con id " + command.workoutProgramId()));
        for (SupplementPlan plan : supplements.findAllByLinkedProgramId(program.id())) {
            plan.unlinkProgram();
            supplements.save(plan);
        }
        workouts.delete(program);
    }
}
