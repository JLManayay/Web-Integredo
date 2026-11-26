-- Registro de pesos por ejercicio para seguir la evolución.
-- Se guarda el nombre del ejercicio (no su id) para que el historial siga
-- aunque el ejercicio se edite o se borre de la rutina.

CREATE TABLE exercise_logs (
    id              UUID PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users(id),
    exercise_name   VARCHAR(120) NOT NULL,
    log_date        DATE NOT NULL,
    weight_kg       NUMERIC(6,2) NOT NULL,
    sets            INTEGER NOT NULL,
    reps            INTEGER NOT NULL,
    note            VARCHAR(200),
    created_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_exercise_logs_user_date ON exercise_logs(user_id, log_date);
