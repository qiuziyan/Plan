CREATE TABLE IF NOT EXISTS app_user (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(30)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_app_user_username ON app_user(username);

CREATE TABLE IF NOT EXISTS dimension (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id    BIGINT,
    name        VARCHAR(30)  NOT NULL,
    description VARCHAR(200),
    color       VARCHAR(16)  NOT NULL DEFAULT '#2E6B5E',
    sort_order  INT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE dimension ADD COLUMN IF NOT EXISTS owner_id BIGINT;

CREATE TABLE IF NOT EXISTS goal (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    dimension_id BIGINT      NOT NULL,
    title        VARCHAR(80) NOT NULL,
    description  VARCHAR(500),
    start_date   DATE        NOT NULL,
    end_date     DATE        NOT NULL,
    closed       BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS measure (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    goal_id         BIGINT       NOT NULL,
    content         VARCHAR(200) NOT NULL,
    unit            VARCHAR(10)  NOT NULL DEFAULT '次',
    target_count    INT          NOT NULL DEFAULT 1,
    completed_count INT          NOT NULL DEFAULT 0,
    sort_order      INT          NOT NULL DEFAULT 0,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_measure_target CHECK (target_count >= 1),
    CONSTRAINT ck_measure_done   CHECK (completed_count >= 0)
);

CREATE TABLE IF NOT EXISTS review (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    goal_id     BIGINT        NOT NULL,
    content     VARCHAR(2000) NOT NULL,
    adjustment  VARCHAR(1000),
    review_date DATE,
    status      VARCHAR(16)   NOT NULL DEFAULT 'pending',
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_dimension_owner ON dimension(owner_id);
CREATE INDEX IF NOT EXISTS idx_goal_dim ON goal(dimension_id);
CREATE INDEX IF NOT EXISTS idx_measure_goal ON measure(goal_id);
CREATE INDEX IF NOT EXISTS idx_review_goal ON review(goal_id);
