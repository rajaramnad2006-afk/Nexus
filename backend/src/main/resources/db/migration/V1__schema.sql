CREATE TABLE roles (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(20) NOT NULL UNIQUE
);
INSERT INTO roles (name) VALUES ('ADMIN');
INSERT INTO roles (name) VALUES ('USER');

CREATE TABLE users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(190) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role_id       BIGINT       NOT NULL,
    enabled       BOOLEAN      NOT NULL,
    created_at    TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id)
);

CREATE TABLE workflows (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT        NOT NULL,
    name          VARCHAR(150)  NOT NULL,
    description   VARCHAR(500),
    instruction   VARCHAR(2000) NOT NULL,
    trigger_event VARCHAR(40)   NOT NULL,
    status        VARCHAR(20)   NOT NULL,
    deleted       BOOLEAN       NOT NULL,
    created_at    TIMESTAMP(6)  NOT NULL,
    CONSTRAINT fk_workflows_user FOREIGN KEY (user_id) REFERENCES users (id)
);
CREATE INDEX idx_workflows_match ON workflows (user_id, trigger_event, status);

CREATE TABLE workflow_steps (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    workflow_id    BIGINT      NOT NULL,
    step_no        INT         NOT NULL,
    step_type      VARCHAR(40) NOT NULL,
    condition_type VARCHAR(20),
    CONSTRAINT fk_steps_workflow FOREIGN KEY (workflow_id) REFERENCES workflows (id)
);

CREATE TABLE events (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT        NOT NULL,
    event_type      VARCHAR(40)   NOT NULL,
    message         VARCHAR(4000) NOT NULL,
    customer_id     BIGINT,
    idempotency_key VARCHAR(100),
    created_at      TIMESTAMP(6)  NOT NULL,
    CONSTRAINT fk_events_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uq_events_idem UNIQUE (user_id, idempotency_key)
);

CREATE TABLE workflow_executions (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    workflow_id     BIGINT        NOT NULL,
    user_id         BIGINT        NOT NULL,
    event_id        BIGINT,
    status          VARCHAR(20)   NOT NULL,
    definition_json TEXT          NOT NULL,
    context_json    TEXT          NOT NULL,
    next_step_index INT           NOT NULL,
    retry_count     INT           NOT NULL,
    error_message   VARCHAR(1000),
    created_at      TIMESTAMP(6)  NOT NULL,
    started_at      TIMESTAMP(6)  NULL,
    finished_at     TIMESTAMP(6)  NULL,
    duration_ms     BIGINT,
    CONSTRAINT fk_exec_workflow FOREIGN KEY (workflow_id) REFERENCES workflows (id),
    CONSTRAINT fk_exec_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_exec_event FOREIGN KEY (event_id) REFERENCES events (id)
);
CREATE INDEX idx_exec_user ON workflow_executions (user_id, status);
CREATE INDEX idx_exec_workflow ON workflow_executions (workflow_id);

CREATE TABLE execution_logs (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    execution_id BIGINT       NOT NULL,
    step_no      INT          NOT NULL,
    step_type    VARCHAR(40)  NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    message      VARCHAR(1000),
    duration_ms  BIGINT       NOT NULL,
    created_at   TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_logs_exec FOREIGN KEY (execution_id) REFERENCES workflow_executions (id)
);

CREATE TABLE retry_logs (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    execution_id BIGINT       NOT NULL,
    step_no      INT          NOT NULL,
    attempt      INT          NOT NULL,
    delay_ms     BIGINT       NOT NULL,
    error        VARCHAR(1000),
    created_at   TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_retry_exec FOREIGN KEY (execution_id) REFERENCES workflow_executions (id)
);

CREATE TABLE complaints (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT        NOT NULL,
    execution_id BIGINT        NOT NULL UNIQUE,
    customer_id  BIGINT,
    message      VARCHAR(4000) NOT NULL,
    category     VARCHAR(30),
    priority     VARCHAR(20),
    sentiment    VARCHAR(20),
    department   VARCHAR(40),
    created_at   TIMESTAMP(6)  NOT NULL,
    CONSTRAINT fk_complaints_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_complaints_exec FOREIGN KEY (execution_id) REFERENCES workflow_executions (id)
);

CREATE TABLE notifications (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT       NOT NULL,
    execution_id BIGINT       NOT NULL,
    step_no      INT          NOT NULL,
    message      VARCHAR(1000) NOT NULL,
    is_read      BOOLEAN      NOT NULL,
    created_at   TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_notif_exec FOREIGN KEY (execution_id) REFERENCES workflow_executions (id),
    CONSTRAINT uq_notif_step UNIQUE (execution_id, step_no)
);
