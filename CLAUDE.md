# Project Instructions for AI Agents

This file provides instructions and context for AI coding agents working on this project.

<!-- BEGIN BEADS INTEGRATION v:1 profile:minimal hash:ca08a54f -->

## Beads Issue Tracker

This project uses **bd (beads)** for issue tracking. Run `bd prime` to see full workflow context and commands.

### Quick Reference

```bash
bd ready              # Find available work
bd show <id>          # View issue details
bd update <id> --claim  # Claim work
bd close <id>         # Complete work
```

### Rules

- Use `bd` for ALL task tracking — do NOT use TodoWrite, TaskCreate, or markdown TODO lists
- Run `bd prime` for detailed command reference and session close protocol
- Use `bd remember` for persistent knowledge — do NOT use MEMORY.md files

## Session Completion

**When ending a work session**, you MUST complete ALL steps below. Work is NOT complete until `git push` succeeds.

**MANDATORY WORKFLOW:**

1. **File issues for remaining work** - Create issues for anything that needs follow-up
2. **Run quality gates** (if code changed) - Tests, linters, builds
3. **Update issue status** - Close finished work, update in-progress items
4. **PUSH TO REMOTE** - This is MANDATORY:
   ```bash
   git pull --rebase
   bd dolt push
   git push
   git status  # MUST show "up to date with origin"
   ```
5. **Clean up** - Clear stashes, prune remote branches
6. **Verify** - All changes committed AND pushed
7. **Hand off** - Provide context for next session

**CRITICAL RULES:**

- Work is NOT complete until `git push` succeeds
- NEVER stop before pushing - that leaves work stranded locally
- NEVER say "ready to push when you are" - YOU must push
- If push fails, resolve and retry until it succeeds

<!-- END BEADS INTEGRATION -->

## Build & Test

```bash
./gradlew build          # Build all modules
./gradlew test           # Run all tests
./gradlew :core:test     # Run tests for a specific module
./gradlew :cli:run       # Run the CLI
```

Java 17. Multi-module Gradle project.

## Architecture Overview

Hexagonal architecture. `core` defines domain and ports; outer modules implement them.

```
email-providers/   → EmailProvider port impl (IMAP, Gmail OAuth)
                         ↓ fetches EmailMessage
parsers/           → TransactionParser port impls (per-bank email parsers)
                         ↓ produces Transaction
storage/           → Repository port impls (MySQL via JDBC + Flyway)
reporting/         → ReportGenerator (reads transactions, produces ReportDataModel)
cli/               → Entry point (Main.java), Picocli commands wired to above modules
core/              → Domain model, port interfaces, repository interfaces (no deps)
```

### Module Details

**`core/`** — zero external dependencies

- `domain/`: `Transaction`, `Category`, `CategoryRule`, `EmailSource`, `EmailMessage`, `SyncWatermark`,
  `TransactionFilter`
- `port/`: `TransactionParser` (interface), `EmailProvider` (interface)
- `repository/`: `TransactionRepository`, `CategoryRepository`, `ConfigRepository`, `EmailSourceRepository`,
  `SyncWatermarkRepository` (interfaces)
- `AppConfig`, `CategoryEngine`

**`parsers/`** — implements `TransactionParser`

- One parser per bank/wallet: HDFC, ICICI, SBI, Axis, Kotak, PhonePe, Paytm, AmazonPay
- `ParserRegistry` — routes emails to the right parser

**`email-providers/`** — implements `EmailProvider`

- `ImapEmailProvider` — generic IMAP
- `GmailOAuthProvider` — Gmail OAuth2
- `JsonFileEmailSourceRepository` — file-backed `EmailSourceRepository`

**`storage/`** — implements all repository interfaces against MySQL

- `MySqlTransactionRepository`, `MySqlCategoryRepository`, `MySqlEmailSourceRepository`, `MySqlSyncWatermarkRepository`
- `DataSourceFactory` — builds JDBC DataSource
- Flyway migrations in `src/main/resources/db/migration/` (V1–V5)

**`reporting/`** — pure read model

- `ReportGenerator` reads from `TransactionRepository`, produces `ReportDataModel`

**`cli/`** — Picocli wiring

- Commands: `ListCommand`, `CategorizeCommand`, `ConfigCommand`, `ReportCommand`
- `Unsupported*Repository` stubs used when a command doesn't need a given repo
- `Main.java` — entry point

### Data Flow

```
Gmail/IMAP → EmailProvider → EmailMessage → TransactionParser → Transaction → MySQL
                                                                               ↓
                                                                        ReportGenerator → ReportDataModel → CLI output
```

### DB Schema (Flyway migrations)

- V1: `email_sources`
- V2: `sync_watermarks`
- V3: `categories` + `category_rules`
- V4: `transactions`
- V5: seed default India categories

## Conventions & Patterns

- **Ports in `core`**: New integrations (parsers, providers, repos) always start with an interface in `core/port/` or
  `core/repository/`
- **No framework in core**: `core` has no Spring, no JDBC — pure Java domain logic only
- **Per-bank parsers**: Each bank/wallet gets its own `*Parser` class in `parsers/` implementing `TransactionParser`
- **Unsupported stubs**: CLI commands that don't need a repo use `Unsupported*Repository` — throws
  `UnsupportedOperationException` rather than passing null
- **In-memory test doubles**: Tests use `InMemory*Repository` classes (in `src/test/`) — no mocking frameworks
- **Package**: All classes under `org.example.<module>` (e.g., `org.example.parsers`, `org.example.storage`)
