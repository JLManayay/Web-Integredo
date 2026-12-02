-- Entrenos movidos de día dentro de la misma semana.
-- Si el programa se elimina, sus cambios también.

CREATE TABLE workout_moves (
    id              UUID PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users(id),
    program_id      UUID NOT NULL REFERENCES workout_programs(id) ON DELETE CASCADE,
    from_date       DATE NOT NULL,
    to_date         DATE NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    UNIQUE (user_id, program_id, from_date)
);

CREATE INDEX idx_workout_moves_user_program ON workout_moves(user_id, program_id);
