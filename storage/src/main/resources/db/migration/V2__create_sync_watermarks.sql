CREATE TABLE IF NOT EXISTS sync_watermarks
(
    id
    VARCHAR
(
    36
) NOT NULL,
    source_id VARCHAR
(
    36
) NOT NULL,
    last_synced_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY
(
    id
),
    UNIQUE KEY uq_sync_watermarks_source
(
    source_id
),
    CONSTRAINT fk_sync_watermarks_source FOREIGN KEY
(
    source_id
) REFERENCES email_sources
(
    id
)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
