CREATE TABLE app_users
(
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('CUSTOMER', 'AGENT', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE TABLE tickets
(
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    subject           VARCHAR(200)     NOT NULL,
    description       TEXT             NOT NULL,
    status            VARCHAR(20)      NOT NULL CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED')),
    category          VARCHAR(20)      NOT NULL,
    priority          VARCHAR(20)      NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    summary           VARCHAR(300),
    triage_source     VARCHAR(20)      NOT NULL,
    triage_confidence DOUBLE PRECISION NOT NULL CHECK (triage_confidence BETWEEN 0 AND 1),
    needs_review      BOOLEAN          NOT NULL DEFAULT FALSE,
    human_override    BOOLEAN          NOT NULL DEFAULT FALSE,
    created_by        VARCHAR(50)      NOT NULL REFERENCES app_users (username),
    assignee          VARCHAR(50)      REFERENCES app_users (username),
    created_at        TIMESTAMPTZ      NOT NULL,
    updated_at        TIMESTAMPTZ      NOT NULL,
    version           BIGINT           NOT NULL DEFAULT 0
);

-- the agent queue: open tickets that need a human look, newest first
CREATE INDEX idx_tickets_review_queue ON tickets (needs_review, status, created_at DESC);
-- "my tickets" for customers
CREATE INDEX idx_tickets_created_by ON tickets (created_by, created_at DESC);
