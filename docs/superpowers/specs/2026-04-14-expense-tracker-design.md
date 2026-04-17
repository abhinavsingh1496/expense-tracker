# Expense Tracker — Design Spec

**Date:** 2026-04-14  
**Language:** Java  
**Build tool:** Gradle (multi-module)

---

## Overview

A personal, single-user expense tracker that fetches transaction emails from one or more email accounts, parses them
into structured transactions, stores them in MySQL, auto-categorizes them, and generates rich HTML reports with
interactive charts.

---

## Module Structure

Gradle multi-module project. Dependency rule: `core` has zero external dependencies; all other modules depend on `core`
only.

```
expense-tracker/
├── core/               # Domain models + interfaces (ports)
├── email-providers/    # Gmail OAuth + generic IMAP adapters
├── parsers/            # Per-bank/wallet parsers + ParserRegistry
├── storage/            # MySQL via JDBC + Flyway migrations
├── reporting/          # HTML report generator (Apache ECharts)
└── cli/                # Picocli entry point — wires all modules
```

### Dependency graph

```
cli → [email-providers, parsers, storage, reporting, core]
email-providers → core
parsers         → core
storage         → core
reporting       → core
```

---

## Domain Model (`core` module)

### Transaction

| Field             | Type               | Notes                                                                                        |
|-------------------|--------------------|----------------------------------------------------------------------------------------------|
| `id`              | UUID               | Primary key                                                                                  |
| `messageId`       | String             | RFC 2822 Message-ID — UNIQUE dedup key                                                       |
| `emailSource`     | EmailSource        | FK                                                                                           |
| `amount`          | BigDecimal         |                                                                                              |
| `currency`        | String             | Default: INR                                                                                 |
| `type`            | Enum               | DEBIT \| CREDIT                                                                              |
| `accountType`     | Enum               | BANK \| CREDIT_CARD \| WALLET                                                                |
| `merchant`        | String             | Nullable                                                                                     |
| `description`     | String             |                                                                                              |
| `transactedAt`    | Instant            | Indexed                                                                                      |
| `category`        | Category           | FK, nullable                                                                                 |
| `subCategory`     | String             | Nullable                                                                                     |
| `metadata`        | Map<String,String> | Stored as JSON — extensible per-parser fields (e.g. creditor, upi_id, card_last4, fund_name) |
| `rawEmailSubject` | String             |                                                                                              |
| `createdAt`       | Instant            |                                                                                              |

### Category

| Field           | Type                 | Notes                                                        |
|-----------------|----------------------|--------------------------------------------------------------|
| `id`            | UUID                 |                                                              |
| `name`          | String               | e.g. "Food & Dining"                                         |
| `subCategories` | List\<String\>       | Derived — distinct sub_category values from associated rules |
| `isSystem`      | boolean              | System (built-in) vs user-defined                            |
| `rules`         | List\<CategoryRule\> | Evaluated in priority order                                  |

### CategoryRule

| Field         | Type   | Notes                         |
|---------------|--------|-------------------------------|
| `matchType`   | Enum   | SENDER \| MERCHANT \| KEYWORD |
| `pattern`     | String | Exact string or regex         |
| `subCategory` | String | Nullable                      |
| `priority`    | int    | Lower = higher priority       |

### EmailSource

| Field          | Type   | Notes                                                |
|----------------|--------|------------------------------------------------------|
| `id`           | UUID   |                                                      |
| `provider`     | Enum   | GMAIL \| IMAP                                        |
| `emailAddress` | String |                                                      |
| `displayName`  | String |                                                      |
| `config`       | JSON   | OAuth tokens (Gmail) or host/port/credentials (IMAP) |

### SyncWatermark

| Field                 | Type    | Notes                    |
|-----------------------|---------|--------------------------|
| `emailSourceId`       | UUID    | PK + FK (one per source) |
| `lastSyncedAt`        | Instant |                          |
| `lastSyncedMessageId` | String  |                          |
| `totalFetched`        | int     |                          |

### Key interfaces (`core`)

```java
interface EmailProvider {
    Stream<EmailMessage> fetchSince(Instant from, Set<String> senderFilter);
}

interface TransactionParser {
    boolean canParse(String senderEmail);
    Optional<Transaction> parse(EmailMessage msg);
}

interface TransactionRepository {
    void saveAll(List<Transaction> transactions);
    boolean existsByMessageId(String messageId);
    List<Transaction> findByDateRange(Instant from, Instant to, TransactionFilter filter);
    void updateCategory(UUID id, String categoryId, String subCategory);
}

interface CategoryRepository {
    List<Category> findAll();
    void save(Category category);
    void saveRule(CategoryRule rule);
}
```

---

## Email Sync Pipeline

Triggered by `expense-tracker sync`. Steps:

1. **Load watermark** — read `SyncWatermark` for each `EmailSource`. First run defaults to 90 days ago (configurable via
   `config set initial-sync-days`, default 90, cannot exceed 90).
2. **Fetch emails** — `EmailProvider.fetchSince(lastSyncedAt, knownSenderAddresses)`.
    - Gmail: uses Gmail API search query `after:{date} from:(sender1 OR sender2 ...)`
    - IMAP: `SEARCH` by date range + sender
    - Returns lazy stream of `EmailMessage` (headers fetched first, body on demand)
3. **Dedup** — for each email check `messageId` against DB. Skip if already stored.
4. **Parse** — `ParserRegistry` looks up parser by sender address. Unrecognised senders are logged but not stored.
5. **Auto-categorize** — `CategoryEngine` evaluates `CategoryRule` list in priority order (SENDER → MERCHANT → KEYWORD).
   Falls back to "Others".
6. **Persist** — batch insert transactions. Update `SyncWatermark.lastSyncedAt = now()`.
7. **Print summary** — `X fetched, Y new, Z skipped (duplicates), W unrecognised senders`

---

## MySQL Schema (`storage` module)

Managed by **Flyway** versioned migrations.

### `email_sources`

```sql
id            CHAR(36)     PRIMARY KEY
provider      VARCHAR(20)  NOT NULL   -- GMAIL | IMAP
email_address VARCHAR(255) NOT NULL UNIQUE
display_name  VARCHAR(255)
config_json   TEXT                    -- OAuth tokens or IMAP config (encrypted at rest recommended)
created_at    DATETIME     NOT NULL
```

### `sync_watermarks`

```sql
email_source_id   CHAR(36)     PRIMARY KEY REFERENCES email_sources(id)
last_synced_at    DATETIME
last_message_id   VARCHAR(512)
total_fetched     INT DEFAULT 0
```

### `categories`

```sql
id            CHAR(36)     PRIMARY KEY
name          VARCHAR(100) NOT NULL UNIQUE
is_system     BOOLEAN      NOT NULL DEFAULT FALSE
display_order INT          NOT NULL DEFAULT 999
```

### `category_rules`

```sql
id            CHAR(36)     PRIMARY KEY
category_id   CHAR(36)     NOT NULL REFERENCES categories(id)
match_type    VARCHAR(20)  NOT NULL   -- SENDER | MERCHANT | KEYWORD
pattern       VARCHAR(255) NOT NULL
sub_category  VARCHAR(100)
priority      INT          NOT NULL DEFAULT 100
```

### `transactions`

```sql
id                CHAR(36)      PRIMARY KEY
message_id        VARCHAR(512)  NOT NULL UNIQUE
email_source_id   CHAR(36)      NOT NULL REFERENCES email_sources(id)
amount            DECIMAL(15,2) NOT NULL
currency          CHAR(3)       NOT NULL DEFAULT 'INR'
type              ENUM('DEBIT','CREDIT') NOT NULL
account_type      ENUM('BANK','CREDIT_CARD','WALLET') NOT NULL
merchant          VARCHAR(255)
description       TEXT
transacted_at     DATETIME      NOT NULL
category_id       CHAR(36)      REFERENCES categories(id)
sub_category      VARCHAR(100)
metadata          JSON                   -- extensible: creditor, upi_id, card_last4, fund_name, etc.
raw_email_subject VARCHAR(500)
created_at        DATETIME      NOT NULL

INDEX idx_transacted_at (transacted_at)
INDEX idx_category (category_id)
INDEX idx_source (email_source_id)
INDEX idx_source_date (email_source_id, transacted_at)
```

### Default categories (seeded by Flyway)

Food & Dining · Travel · Shopping · Bills & Utilities · Entertainment · Health · Investments · Transfers · Others

---

## Email Providers (`email-providers` module)

### GmailOAuthProvider

- Uses **Google Gmail API** Java client library
- OAuth2 flow: opens browser for consent on first run, stores refresh token in `email_sources.config_json`
- Handles token refresh automatically

### ImapEmailProvider

- Uses **Jakarta Mail** (formerly JavaMail)
- Connects via SSL/TLS, searches by date + sender
- Config (host, port, username, password) stored in `email_sources.config_json`

---

## Parsers (`parsers` module)

### ParserRegistry

- Maintains a map of `senderEmail → TransactionParser`
- On startup, all parsers register their known sender addresses
- Routes each `EmailMessage` to the correct parser

### Built-in parsers (India-first)

| Parser          | Sender addresses                          |
|-----------------|-------------------------------------------|
| HdfcParser      | alerts@hdfcbank.net, noreply@hdfcbank.com |
| IciciParser     | alerts@icicibank.com                      |
| SbiParser       | sbialerts@sbi.co.in                       |
| AxisParser      | alerts@axisbank.com                       |
| KotakParser     | alerts@kotak.com                          |
| PaytmParser     | noreply@paytm.com                         |
| PhonePeParser   | noreply@phonepe.com                       |
| AmazonPayParser | no-reply@amazon.in                        |

Each parser uses regex against email subject + body to extract: amount, type, merchant, transactedAt, accountType, and
any metadata fields.

---

## Categorization (`core` module — CategoryEngine)

Rules are evaluated in priority order per transaction:

1. **SENDER match** — sender email equals pattern (highest confidence)
2. **MERCHANT match** — merchant name contains/equals pattern
3. **KEYWORD match** — description contains pattern

First matching rule wins. Falls back to "Others" category if no rule matches.

Users can add rules via `expense-tracker config add-rule` or override system rules by creating a user rule with higher
priority.

---

## CLI Commands (`cli` module — Picocli)

| Command                                                                                                                 | Description                                                                     |
|-------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------|
| `config add-source --provider gmail --email <email>`                                                                    | Register Gmail account (OAuth browser flow)                                     |
| `config add-source --provider imap --host <h> --port <p> --email <e>`                                                   | Register IMAP account                                                           |
| `config list-sources`                                                                                                   | List registered email sources                                                   |
| `config add-rule --category <name> --match-type <type> --pattern <p> [--sub-category <s>]`                              | Add categorization rule                                                         |
| `config list-rules`                                                                                                     | List all category rules                                                         |
| `config set initial-sync-days <n>`                                                                                      | Set default lookback window (1–90 days; values > 90 are rejected with an error) |
| `sync [--source <email>] [--from <date>]`                                                                               | Fetch and parse emails since watermark                                          |
| `list [--from <d>] [--to <d>] [--category <c>] [--type DEBIT\|CREDIT] [--account-type <t>] [--export csv --out <file>]` | Query transactions                                                              |
| `categorize --id <uuid> --category <name> [--sub-category <s>]`                                                         | Manually set category on a transaction                                          |
| `categorize --interactive`                                                                                              | Fuzzy-search transactions and update category interactively                     |
| `report [--from <d>] [--to <d>] [--year <y>] [--out <file>]`                                                            | Generate HTML report (default: last 6 months), auto-open in browser             |

---

## Reporting (`reporting` module)

Generates a **single self-contained HTML file** with Apache ECharts bundled inline (no CDN — works offline). Opened via
`Desktop.browse()`.

### Report sections

1. **Summary header** — total spend, total credit, net cashflow, transaction count, breakdown by account type
2. **Month-on-month trend** — grouped bar chart (Debit vs Credit per month), clickable to drill into month
3. **Category breakdown** — donut chart (spend share) + stacked bar (month-by-month per category), click for subcategory
4. **Account-wise split** — pie chart: Bank vs Credit Card vs Wallet (debits and credits separately)
5. **Top merchants** — horizontal bar chart, top 10 by total spend
6. **Investment tracking** — cumulative investment line + monthly bar (from Investments category)
7. **Transaction table** — full paginated, sortable, searchable table for the report period

---

## App Configuration

Stored in `~/.expense-tracker/config.properties` (created on first run). Contains:

- MySQL connection URL, username, password
- `initial.sync.days` (default 90)

The `config add-source` command updates this file for email source credentials. DB connection details are prompted once
on first run.

---

## Key Libraries

| Library                      | Purpose                               |
|------------------------------|---------------------------------------|
| Picocli                      | CLI framework                         |
| Google Gmail API Java Client | Gmail OAuth + email fetch             |
| Jakarta Mail                 | IMAP support                          |
| HikariCP                     | MySQL connection pooling              |
| Flyway                       | DB schema migrations                  |
| Jackson                      | JSON serialization (metadata, config) |
| Apache ECharts (JS)          | Interactive charts in HTML reports    |
| JUnit 5                      | Testing                               |

---

## Future Extensions (out of scope for v1)

- REST API module (Spring Boot or Javalin) for a future web/mobile UI
- AI-assisted classification for unrecognised email formats
- Budget alerts and spending limits
- Multi-currency support
- Export to Google Sheets
