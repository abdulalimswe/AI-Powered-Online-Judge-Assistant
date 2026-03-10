-- ══════════════════════════════════════════════════════
-- AI-Powered Online Judge Assistant — Full Database Schema
-- ══════════════════════════════════════════════════════

-- Copy of Flyway migration V1 for documentation purposes.
-- See: backend/src/main/resources/db/migration/V1__initial_schema.sql

CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,       -- BCrypt hash (cost 12)
    role          ENUM('ADMIN','USER') NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE problems (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    title                VARCHAR(255)  NOT NULL,
    description          LONGTEXT      NOT NULL,
    difficulty_label     ENUM('EASY','MEDIUM','HARD') NOT NULL DEFAULT 'MEDIUM',
    predicted_difficulty ENUM('EASY','MEDIUM','HARD') NULL,       -- from ML service
    time_limit_ms        INT           NOT NULL DEFAULT 2000,
    memory_limit_mb      INT           NOT NULL DEFAULT 256,
    created_by           BIGINT        NOT NULL,                  -- FK → users.id
    tags                 VARCHAR(500)  NULL,                       -- comma-separated
    is_active            BOOLEAN       NOT NULL DEFAULT TRUE,      -- soft delete
    created_at           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE test_cases (
    id              BIGINT    NOT NULL AUTO_INCREMENT,
    problem_id      BIGINT    NOT NULL,
    input           LONGTEXT  NOT NULL,
    expected_output LONGTEXT  NOT NULL,
    is_sample       BOOLEAN   NOT NULL DEFAULT FALSE,  -- visible to users pre-submission
    ordinal         INT       NOT NULL DEFAULT 0,      -- execution order
    PRIMARY KEY (id),
    FOREIGN KEY (problem_id) REFERENCES problems(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE submissions (
    id               BIGINT   NOT NULL AUTO_INCREMENT,
    user_id          BIGINT   NOT NULL,
    problem_id       BIGINT   NOT NULL,
    language         ENUM('JAVA','CPP','PYTHON') NOT NULL,
    source_code      LONGTEXT NOT NULL,
    verdict          ENUM('PENDING','ACCEPTED','WRONG_ANSWER','TIME_LIMIT_EXCEEDED',
                          'MEMORY_LIMIT_EXCEEDED','COMPILATION_ERROR','RUNTIME_ERROR')
                     NOT NULL DEFAULT 'PENDING',
    runtime_ms       INT      NULL,
    memory_kb        INT      NULL,
    test_case_passed INT      NOT NULL DEFAULT 0,
    test_case_total  INT      NOT NULL DEFAULT 0,
    error_message    TEXT     NULL,
    submitted_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (user_id)    REFERENCES users(id),
    FOREIGN KEY (problem_id) REFERENCES problems(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ai_analysis (
    id                         BIGINT         NOT NULL AUTO_INCREMENT,
    submission_id              BIGINT         NOT NULL UNIQUE,
    status                     ENUM('PENDING','COMPLETE','FAILED') NOT NULL DEFAULT 'PENDING',
    -- Code quality
    bug_risk_probability       DECIMAL(5,4)   NULL,   -- 0.0000 – 1.0000
    code_quality_score         DECIMAL(5,2)   NULL,   -- 0.00 – 100.00
    complexity_score           DECIMAL(5,2)   NULL,   -- 0.00 – 100.00
    -- Structural features
    lines_of_code              INT            NULL,
    cyclomatic_complexity      INT            NULL,
    nesting_depth              INT            NULL,
    loop_count                 INT            NULL,
    condition_count            INT            NULL,
    function_count             INT            NULL,
    feature_vector_json        JSON           NULL,
    -- Plagiarism
    plagiarism_score           DECIMAL(5,4)   NULL,   -- cosine similarity 0–1
    most_similar_submission_id BIGINT         NULL,
    is_plagiarism_flagged      BOOLEAN        NOT NULL DEFAULT FALSE,
    -- Difficulty prediction
    predicted_difficulty       ENUM('EASY','MEDIUM','HARD') NULL,
    difficulty_confidence      DECIMAL(5,4)   NULL,
    -- Smart hints
    hints_json                 JSON           NULL,
    analyzed_at                TIMESTAMP      NULL,
    created_at                 TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (submission_id) REFERENCES submissions(id) ON DELETE CASCADE,
    FOREIGN KEY (most_similar_submission_id) REFERENCES submissions(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE user_problem_stats (
    user_id            BIGINT    NOT NULL,
    problem_id         BIGINT    NOT NULL,
    attempts           INT       NOT NULL DEFAULT 0,
    is_solved          BOOLEAN   NOT NULL DEFAULT FALSE,
    last_submission_id BIGINT    NULL,
    first_accepted_at  TIMESTAMP NULL,
    updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, problem_id),
    FOREIGN KEY (user_id)            REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (problem_id)         REFERENCES problems(id) ON DELETE CASCADE,
    FOREIGN KEY (last_submission_id) REFERENCES submissions(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

