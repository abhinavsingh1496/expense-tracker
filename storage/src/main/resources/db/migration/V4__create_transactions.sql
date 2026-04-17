CREATE TABLE IF NOT EXISTS transactions
(
    id
    VARCHAR
(
    36
) NOT NULL,
    message_id VARCHAR
(
    500
) NOT NULL,
    email_source_id VARCHAR
(
    36
),
    amount DECIMAL
(
    15,
    2
) NOT NULL,
    currency VARCHAR
(
    10
) NOT NULL DEFAULT 'INR',
    type VARCHAR
(
    10
) NOT NULL,
    account_type VARCHAR
(
    20
) NOT NULL,
    merchant VARCHAR
(
    255
),
    description TEXT,
    transacted_at TIMESTAMP NOT NULL,
    category_id VARCHAR
(
    36
),
    sub_category VARCHAR
(
    255
),
    raw_email_subject TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY
(
    id
),
    UNIQUE KEY uq_transactions_message_id
(
    message_id
),
    KEY idx_transactions_transacted_at
(
    transacted_at
),
    KEY idx_transactions_email_source
(
    email_source_id
),
    KEY idx_transactions_category
(
    category_id
),
    CONSTRAINT fk_transactions_email_source FOREIGN KEY
(
    email_source_id
) REFERENCES email_sources
(
    id
),
    CONSTRAINT fk_transactions_category FOREIGN KEY
(
    category_id
) REFERENCES categories
(
    id
)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
