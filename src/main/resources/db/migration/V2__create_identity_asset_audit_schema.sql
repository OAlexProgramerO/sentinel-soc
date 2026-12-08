CREATE TABLE sentinel.actors (
    id UUID PRIMARY KEY,
    issuer VARCHAR(512) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_actors_issuer_subject UNIQUE (issuer, subject),
    CONSTRAINT ck_actors_issuer_not_blank CHECK (length(trim(issuer)) > 0),
    CONSTRAINT ck_actors_subject_not_blank CHECK (length(trim(subject)) > 0)
);

CREATE TABLE sentinel.assets (
    id UUID PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    asset_type VARCHAR(32) NOT NULL,
    description VARCHAR(1000),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_assets_name_not_blank CHECK (length(trim(name)) > 0),
    CONSTRAINT ck_assets_type CHECK (
        asset_type IN ('WORKSTATION', 'SERVER', 'APPLICATION', 'NETWORK_DEVICE')
    ),
    CONSTRAINT ck_assets_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_assets_status_name ON sentinel.assets (status, name, id);

CREATE TABLE sentinel.audit_entries (
    id UUID PRIMARY KEY,
    actor_id UUID NOT NULL REFERENCES sentinel.actors (id) ON DELETE RESTRICT,
    action VARCHAR(32) NOT NULL,
    target_type VARCHAR(16) NOT NULL,
    target_id UUID NOT NULL REFERENCES sentinel.assets (id) ON DELETE RESTRICT,
    outcome VARCHAR(12) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_audit_entries_action CHECK (
        action IN ('ASSET_REGISTERED', 'ASSET_UPDATED', 'ASSET_DEACTIVATED')
    ),
    CONSTRAINT ck_audit_entries_target_type CHECK (target_type = 'ASSET'),
    CONSTRAINT ck_audit_entries_outcome CHECK (outcome = 'SUCCESS')
);

CREATE INDEX idx_audit_entries_actor_time ON sentinel.audit_entries (actor_id, occurred_at DESC);
CREATE INDEX idx_audit_entries_target ON sentinel.audit_entries (target_id, occurred_at DESC);

REVOKE UPDATE, DELETE, TRUNCATE ON sentinel.audit_entries FROM sentinel_runtime;
