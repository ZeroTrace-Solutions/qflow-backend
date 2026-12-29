-- Core QFlow domain schema

CREATE TABLE images (
    id          UUID PRIMARY KEY,
    image_url   VARCHAR(2048) NOT NULL,
    storage_key VARCHAR(512),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id         UUID PRIMARY KEY,
    username   VARCHAR(100) NOT NULL UNIQUE,
    email      VARCHAR(255) NOT NULL UNIQUE,
    password   VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ
);

CREATE TABLE tutors (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    name    VARCHAR(255) NOT NULL,
    dob     DATE
);

CREATE TABLE students (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    name    VARCHAR(255) NOT NULL,
    dob     DATE
);

CREATE TABLE exams (
    id            UUID PRIMARY KEY,
    title         VARCHAR(255) NOT NULL,
    description   TEXT,
    share_code    VARCHAR(64) UNIQUE,
    image_id      UUID REFERENCES images (id) ON DELETE SET NULL,
    start_date    TIMESTAMPTZ,
    end_date      TIMESTAMPTZ,
    duration_mins INT,
    is_retriable  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by    UUID         NOT NULL REFERENCES tutors (user_id),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_exams_created_by ON exams (created_by);
CREATE INDEX idx_exams_date_range ON exams (start_date, end_date);

CREATE TABLE questions (
    id         UUID PRIMARY KEY,
    type       VARCHAR(20) NOT NULL CHECK (type IN ('Choices', 'TrueFalse', 'Written')),
    body       TEXT        NOT NULL,
    image_id   UUID REFERENCES images (id) ON DELETE SET NULL,
    points     INT         NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ
);

CREATE TABLE options (
    id          UUID PRIMARY KEY,
    question_id UUID        NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    body        TEXT        NOT NULL,
    is_correct  BOOLEAN     NOT NULL DEFAULT FALSE,
    point       INT         NOT NULL DEFAULT 0,
    image_id    UUID REFERENCES images (id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_options_question_id ON options (question_id);

CREATE TABLE exam_questions (
    exam_id     UUID NOT NULL REFERENCES exams (id) ON DELETE CASCADE,
    question_id UUID NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    position    INT  NOT NULL DEFAULT 0,
    PRIMARY KEY (exam_id, question_id)
);

CREATE INDEX idx_exam_questions_exam_position ON exam_questions (exam_id, position);

CREATE TABLE exam_attempts (
    id             UUID PRIMARY KEY,
    exam_id        UUID        NOT NULL REFERENCES exams (id) ON DELETE CASCADE,
    student_id     UUID        NOT NULL REFERENCES students (user_id) ON DELETE CASCADE,
    attempt_number INT         NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS'
                               CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'GRADED')),
    score          INT         NOT NULL DEFAULT 0,
    started_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    submitted_at   TIMESTAMPTZ,
    CONSTRAINT uq_exam_attempts_exam_student_number UNIQUE (exam_id, student_id, attempt_number)
);

CREATE INDEX idx_exam_attempts_exam_student ON exam_attempts (exam_id, student_id);

CREATE TABLE answers (
    id          UUID PRIMARY KEY,
    attempt_id  UUID        NOT NULL REFERENCES exam_attempts (id) ON DELETE CASCADE,
    student_id  UUID        NOT NULL REFERENCES students (user_id) ON DELETE CASCADE,
    question_id UUID        NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    option_id   UUID REFERENCES options (id) ON DELETE SET NULL,
    score       INT         NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_answers_attempt_question UNIQUE (attempt_id, question_id)
);

CREATE INDEX idx_answers_attempt_id ON answers (attempt_id);

CREATE TABLE leader_boards (
    exam_id         UUID        NOT NULL REFERENCES exams (id) ON DELETE CASCADE,
    student_id      UUID        NOT NULL REFERENCES students (user_id) ON DELETE CASCADE,
    best_attempt_id UUID REFERENCES exam_attempts (id) ON DELETE SET NULL,
    score           INT         NOT NULL DEFAULT 0,
    time_taken_mins INT,
    logged_in       TIMESTAMPTZ,
    finished_in     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (exam_id, student_id)
);

CREATE INDEX idx_leader_boards_ranking ON leader_boards (exam_id, score, time_taken_mins);
