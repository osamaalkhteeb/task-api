CREATE TABLE app_user (
    id            UUID         PRIMARY KEY,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE UNIQUE INDEX uq_app_user_email ON app_user (email);

CREATE TABLE task (
    id          UUID          PRIMARY KEY,
    owner_id    UUID          NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    title       VARCHAR(200)  NOT NULL,
    description VARCHAR(2000),
    status      VARCHAR(20)   NOT NULL,
    due_date    DATE,
    created_at  TIMESTAMPTZ   NOT NULL,
    updated_at  TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_task_owner_status_created ON task (owner_id, status, created_at DESC);
