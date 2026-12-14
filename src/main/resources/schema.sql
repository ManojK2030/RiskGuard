-- RiskGuard schema (MySQL 8). Idempotent: safe to run on every startup.
-- Indexes target the columns used in WHERE / JOIN / ORDER BY clauses of the
-- repository queries (status filters, per-entity score/audit lookups,
-- velocity check on source_account + created_at).

CREATE TABLE IF NOT EXISTS users (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL,
    password    VARCHAR(255) NOT NULL,
    email       VARCHAR(100) NOT NULL,
    role        VARCHAR(20)  NOT NULL,
    created_at  DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS risk_entities (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    entity_type         VARCHAR(20)    NOT NULL,
    reference_id        VARCHAR(100),
    amount              DECIMAL(15, 2),
    currency            VARCHAR(10),
    source_account      VARCHAR(50),
    destination_account VARCHAR(50),
    submitted_by        BIGINT         NOT NULL,
    created_at          DATETIME(6),
    status              VARCHAR(20)    NOT NULL,
    deleted             BIT            NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT fk_risk_entities_submitted_by FOREIGN KEY (submitted_by) REFERENCES users (id),
    INDEX idx_risk_entities_status (status),
    INDEX idx_risk_entities_submitted_by (submitted_by),
    INDEX idx_risk_entities_source_created (source_account, created_at)
);

CREATE TABLE IF NOT EXISTS risk_scores (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    risk_entity_id BIGINT      NOT NULL,
    strategy_used  VARCHAR(50) NOT NULL,
    score          INT         NOT NULL,
    risk_level     VARCHAR(20) NOT NULL,
    scored_at      DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_risk_scores_entity FOREIGN KEY (risk_entity_id) REFERENCES risk_entities (id),
    INDEX idx_risk_scores_entity (risk_entity_id)
);

CREATE TABLE IF NOT EXISTS scoring_rules (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    rule_name       VARCHAR(100)   NOT NULL,
    rule_type       VARCHAR(50)    NOT NULL,
    threshold_value DECIMAL(15, 2),
    weight          DECIMAL(5, 2)  NOT NULL,
    active          BIT            NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS audit_records (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    action       VARCHAR(50) NOT NULL,
    performed_by BIGINT      NOT NULL,
    entity_id    BIGINT,
    details      TEXT,
    timestamp    DATETIME(6),
    ip_address   VARCHAR(45),
    PRIMARY KEY (id),
    CONSTRAINT fk_audit_performed_by FOREIGN KEY (performed_by) REFERENCES users (id),
    CONSTRAINT fk_audit_entity FOREIGN KEY (entity_id) REFERENCES risk_entities (id),
    INDEX idx_audit_entity (entity_id),
    INDEX idx_audit_timestamp (timestamp)
);
