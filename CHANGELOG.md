# Changelog

## v0.1.0 — Initial Release

### What's Included

**Architecture**
- Hexagonal (ports & adapters) design with six Gradle modules: `core`, `parsers`, `email-providers`, `storage`, `reporting`, `cli`
- `core` has zero external dependencies — pure Java domain model and port interfaces
- All integrations (email, storage, parsers) are swappable implementations of `core` ports

**Email Sources**
- Gmail via OAuth2 (browser consent flow, token persistence)
- Generic IMAP support

**Transaction Parsers**
- HDFC Bank (UPI debit/credit, credit card)
- ICICI Bank (UPI/IMPS, credit card)
- SBI (debit/credit alerts)
- Axis Bank
- Kotak Mahindra Bank
- PhonePe
- Paytm
- Amazon Pay

**Storage**
- MySQL with Flyway migrations (V1–V5)
- Schema: email sources, sync watermarks, categories, category rules, transactions
- Seeded with default India expense categories

**CLI Commands**
- `sync` — fetch emails, parse transactions, store new ones (incremental via watermarks)
- `list` — view transactions with filters
- `categorize` — interactively assign categories
- `report` — monthly spending summary
- `config source add/list` — manage email sources
- `config rule add/list` — manage auto-categorization rules

**Auto-Categorization**
- Keyword-based rules engine (`CategoryEngine`) maps merchant names to categories automatically on sync

### Known Limitations
- CLI only — no REST API or web UI
- India-focused parsers; no international bank support yet
- No detection of self-transfers between your own accounts

---

## Roadmap

### Near Term
- Self-transfer detection — automatically identify and neutralize transfers between your own accounts (e.g. SBI → ICICI) so they don't inflate expense totals
- Additional parsers: Yes Bank, IndusInd, HDFC credit card PDF statements

### Future
- International transaction tracking with multi-currency support
- REST API module
- Web UI / dashboard
