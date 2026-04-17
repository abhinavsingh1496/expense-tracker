CREATE TABLE IF NOT EXISTS email_sources
(
    id
    VARCHAR
(
    36
) NOT NULL,
    provider VARCHAR
(
    20
) NOT NULL,
    email_address VARCHAR
(
    255
) NOT NULL,
    display_name VARCHAR
(
    255
),
    config_json TEXT,
    PRIMARY KEY
(
    id
),
    UNIQUE KEY uq_email_sources_email
(
    email_address
)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
