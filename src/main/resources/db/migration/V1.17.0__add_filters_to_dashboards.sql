CREATE TABLE dashboard_filters
(
    id             BIGSERIAL PRIMARY KEY,
    dashboard_id   BIGINT       NOT NULL,
    filter_key     VARCHAR(64)  NOT NULL,
    label          VARCHAR(255) NOT NULL,
    kind           VARCHAR(16)  NOT NULL,
    type           VARCHAR(16),
    multiple       BOOLEAN      NOT NULL DEFAULT FALSE,
    options        TEXT[],
    default_values TEXT[],
    ordering       INT          NOT NULL DEFAULT 0,

    CONSTRAINT fk_dashboard_filters_dashboard FOREIGN KEY (dashboard_id) REFERENCES dashboards (id) ON DELETE CASCADE,
    CONSTRAINT uq_dashboard_filters_dashboard_key UNIQUE (dashboard_id, filter_key),
    CONSTRAINT ck_dashboard_filters_kind CHECK (kind IN ('website', 'period', 'url_path', 'variable')),
    CONSTRAINT ck_dashboard_filters_type CHECK (type IS NULL OR type IN ('text', 'number', 'date', 'select'))
);

CREATE TABLE dashboard_filter_targets
(
    id        BIGSERIAL PRIMARY KEY,
    filter_id BIGINT       NOT NULL,
    query_id  BIGINT       NOT NULL,
    variable  VARCHAR(128) NOT NULL,

    CONSTRAINT fk_dashboard_filter_targets_filter FOREIGN KEY (filter_id) REFERENCES dashboard_filters (id) ON DELETE CASCADE,
    CONSTRAINT fk_dashboard_filter_targets_query FOREIGN KEY (query_id) REFERENCES queries (id) ON DELETE CASCADE,
    CONSTRAINT uq_dashboard_filter_targets UNIQUE (filter_id, query_id, variable)
);

CREATE INDEX idx_dashboard_filter_targets_query ON dashboard_filter_targets (query_id);
