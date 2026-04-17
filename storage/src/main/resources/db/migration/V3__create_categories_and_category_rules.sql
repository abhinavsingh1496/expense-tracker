CREATE TABLE IF NOT EXISTS categories
(
    id
    VARCHAR
(
    36
) NOT NULL,
    name VARCHAR
(
    255
) NOT NULL,
    is_system BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY
(
    id
),
    UNIQUE KEY uq_categories_name
(
    name
)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS category_rules
(
    id
    VARCHAR
(
    36
) NOT NULL,
    category_id VARCHAR
(
    36
) NOT NULL,
    match_type VARCHAR
(
    20
) NOT NULL,
    pattern VARCHAR
(
    500
) NOT NULL,
    sub_category VARCHAR
(
    255
),
    priority INT NOT NULL DEFAULT 0,
    PRIMARY KEY
(
    id
),
    KEY idx_category_rules_category
(
    category_id
),
    CONSTRAINT fk_category_rules_category FOREIGN KEY
(
    category_id
) REFERENCES categories
(
    id
) ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
