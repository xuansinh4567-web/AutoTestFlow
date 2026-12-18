-- AutoTestFlow - MySQL 8 schema (tham khảo; dev mặc định dùng H2 + JPA ddl-auto)
CREATE DATABASE IF NOT EXISTS autotestflow CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE autotestflow;

CREATE TABLE projects (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(150) NOT NULL UNIQUE,
    description VARCHAR(1000),
    base_url    VARCHAR(500),
    created_at  DATETIME(6) NOT NULL
);

CREATE TABLE test_suites (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id  BIGINT NOT NULL,
    name        VARCHAR(150) NOT NULL,
    description VARCHAR(1000),
    created_at  DATETIME(6) NOT NULL,
    CONSTRAINT fk_suite_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE
);

CREATE TABLE test_cases (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    suite_id    BIGINT NOT NULL,
    name        VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    start_url   VARCHAR(500),
    created_at  DATETIME(6) NOT NULL,
    CONSTRAINT fk_case_suite FOREIGN KEY (suite_id) REFERENCES test_suites (id) ON DELETE CASCADE
);

CREATE TABLE test_steps (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_id        BIGINT NOT NULL,
    step_order     INT NOT NULL,
    action         VARCHAR(30) NOT NULL,
    locator_type   VARCHAR(20),
    locator_value  VARCHAR(500),
    input_value    VARCHAR(1000),
    expected_value VARCHAR(1000),
    timeout_ms     INT,
    CONSTRAINT fk_step_case FOREIGN KEY (case_id) REFERENCES test_cases (id) ON DELETE CASCADE,
    INDEX idx_step_case_order (case_id, step_order)
);

CREATE TABLE test_runs (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_id       BIGINT NOT NULL,
    status        VARCHAR(20) NOT NULL,
    started_at    DATETIME(6),
    finished_at   DATETIME(6),
    duration_ms   BIGINT,
    total_steps   INT NOT NULL DEFAULT 0,
    passed_steps  INT NOT NULL DEFAULT 0,
    error_message VARCHAR(2000),
    created_at    DATETIME(6) NOT NULL,
    CONSTRAINT fk_run_case FOREIGN KEY (case_id) REFERENCES test_cases (id) ON DELETE CASCADE,
    INDEX idx_run_status (status),
    INDEX idx_run_created (created_at)
);

CREATE TABLE test_run_logs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    run_id          BIGINT NOT NULL,
    step_order      INT NOT NULL,
    action          VARCHAR(30) NOT NULL,
    status          VARCHAR(20) NOT NULL,
    message         VARCHAR(2000),
    screenshot_path VARCHAR(500),
    duration_ms     BIGINT,
    created_at      DATETIME(6) NOT NULL,
    CONSTRAINT fk_log_run FOREIGN KEY (run_id) REFERENCES test_runs (id) ON DELETE CASCADE
);
