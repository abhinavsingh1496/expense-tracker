# Expense Tracker

A personal expense tracker that fetches transaction emails from your inbox, parses them, and lets you categorize, list, and report on your spending from the command line.

## Prerequisites

- Java 21+
- MySQL 8+ (for storage)
- Gradle (wrapper included — no separate install needed)

## Building

```bash
./gradlew build
```

Run tests only:

```bash
./gradlew test
```

## Database Setup

The app uses Flyway to manage schema migrations. Point it at a MySQL database by setting these environment variables (or a config file — see [Configuration](#configuration)):

```bash
export DB_URL=jdbc:mysql://localhost:3306/expense_tracker
export DB_USER=youruser
export DB_PASSWORD=yourpassword
```

Migrations run automatically on first startup and create the following tables:

| Migration | Table(s) |
|-----------|----------|
| V1 | `email_sources` |
| V2 | `sync_watermarks` |
| V3 | `categories`, `category_rules` |
| V4 | `transactions` |
| V5 | Seed default India categories |

## Running the CLI

```bash
./gradlew :cli:run --args="<command> [options]"
```

Or build a fat jar and run it directly:

```bash
./gradlew :cli:shadowJar   # if shadow plugin is configured
java -jar cli/build/libs/cli-1.0-SNAPSHOT.jar <command> [options]
```

---

## CLI Commands

### `expense-tracker --help`

Show all available commands and top-level options.

---

### `config` — Manage configuration

#### Add an email source

```bash
./gradlew :cli:run --args="config add-source --provider IMAP --email you@example.com --host imap.example.com --port 993"
```

You will be prompted for your password. The password is stored in the database as part of the IMAP config.

Options:

| Option | Required | Default | Description |
|--------|----------|---------|-------------|
| `--provider` | Yes | — | `IMAP` (Gmail OAuth not yet supported) |
| `--email` | Yes | — | Your email address (also used as IMAP username) |
| `--host` | Yes (IMAP) | — | IMAP server hostname |
| `--port` | No | `993` | IMAP port |
| `--display-name` | No | — | Optional label |

#### List configured sources

```bash
./gradlew :cli:run --args="config list-sources"
```

#### Add a categorization rule

```bash
./gradlew :cli:run --args="config add-rule --category Food --match-type MERCHANT --pattern Swiggy"
./gradlew :cli:run --args="config add-rule --category Travel --match-type KEYWORD --pattern 'Uber' --sub-category Cab --priority 1"
```

Match types: `SENDER`, `MERCHANT`, `KEYWORD`

#### List categorization rules

```bash
./gradlew :cli:run --args="config list-rules"
```

#### Set a config property

```bash
./gradlew :cli:run --args="config set key value"
```

---

### `sync` — Fetch and parse transaction emails

Fetches emails from all configured sources, parses them, auto-categorizes, and saves new transactions.

```bash
./gradlew :cli:run --args="sync"
```

Sync only a specific source:

```bash
./gradlew :cli:run --args="sync --source you@example.com"
```

On the first sync, emails from the past 90 days are fetched. Subsequent syncs pick up from the last sync watermark.

Supported banks/wallets: HDFC, ICICI, SBI, Axis, Kotak, PhonePe, Paytm, AmazonPay.

---

### `list` — List transactions

```bash
./gradlew :cli:run --args="list"
```

Defaults to the current month. All options:

```bash
./gradlew :cli:run --args="list --from 2025-01-01 --to 2025-03-31 --category Food --type DEBIT --account-type CREDIT_CARD"
```

Output as CSV:

```bash
./gradlew :cli:run --args="list --csv"
```

| Option | Description |
|--------|-------------|
| `--from` | Start date `yyyy-MM-dd` (default: start of current month) |
| `--to` | End date `yyyy-MM-dd` (default: now) |
| `--category` | Filter by category ID |
| `--type` | `DEBIT` or `CREDIT` |
| `--account-type` | `BANK`, `CREDIT_CARD`, or `WALLET` |
| `--csv` | Output as CSV instead of a table |

---

### `categorize` — Categorize a transaction

#### By transaction ID

```bash
./gradlew :cli:run --args="categorize --id <uuid> --category Food --sub-category Groceries"
```

#### Interactively (fuzzy search)

```bash
./gradlew :cli:run --args="categorize --interactive"
```

You will be prompted to search by merchant name, amount, or date. Select a transaction and category from the numbered list.

---

### `report` — Generate an HTML expense report

Generates a report and opens it in your default browser.

```bash
./gradlew :cli:run --args="report"
```

Custom date range or output path:

```bash
./gradlew :cli:run --args="report --from 2025-01-01 --to 2025-12-31 --output /tmp/my-report.html"
```

| Option | Description |
|--------|-------------|
| `--from` | Start date (default: 12 months ago) |
| `--to` | End date (default: today) |
| `--output` | Output file path (default: a temp file) |

---

## Configuration

App config is stored in the database via `config set`. Environment variables for the database connection:

| Variable | Description |
|----------|-------------|
| `DB_URL` | JDBC URL, e.g. `jdbc:mysql://localhost:3306/expense_tracker` |
| `DB_USER` | Database username |
| `DB_PASSWORD` | Database password |

---

## Architecture

Hexagonal architecture — `core` defines domain and ports; outer modules implement them.

```
email-providers/  → EmailProvider (IMAP, Gmail OAuth)
parsers/          → TransactionParser (per-bank email parsers)
storage/          → Repository implementations (MySQL + Flyway)
reporting/        → ReportGenerator → HTML report
cli/              → Picocli commands, entry point (Main.java)
core/             → Domain model + port/repository interfaces (no external deps)
```
