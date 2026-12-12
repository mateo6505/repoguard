CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE scans (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    repo_url VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    finished_at TIMESTAMPTZ,
    findings_count INTEGER NOT NULL DEFAULT 0,
    error TEXT,
    recommendation_json TEXT
);

CREATE INDEX idx_scans_user_id ON scans(user_id);

CREATE TABLE tool_runs (
    id UUID PRIMARY KEY,
    scan_id UUID NOT NULL REFERENCES scans(id) ON DELETE CASCADE,
    tool VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    duration_ms BIGINT NOT NULL DEFAULT 0,
    error TEXT
);

CREATE INDEX idx_tool_runs_scan_id ON tool_runs(scan_id);

CREATE TABLE findings (
    id UUID PRIMARY KEY,
    scan_id UUID NOT NULL REFERENCES scans(id) ON DELETE CASCADE,
    tool VARCHAR(20) NOT NULL,
    category VARCHAR(20) NOT NULL,
    rule_id VARCHAR(255) NOT NULL,
    title VARCHAR(500) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    file_path VARCHAR(1000) NOT NULL,
    line_number INTEGER,
    snippet VARCHAR(500),
    description TEXT
);

CREATE INDEX idx_findings_scan_id ON findings(scan_id);
