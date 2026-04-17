# ReportGenerator + Categorize Interactive Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:
> executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Set up a Gradle multi-module project, implement core domain models and repository interfaces, build a
self-contained ECharts HTML ReportGenerator, and implement the `categorize --interactive` CLI command with fuzzy search.

**Architecture:** Three Gradle modules — `core` (domain models + interfaces with zero external deps), `reporting` (HTML
generation, depends on `core`), `cli` (Picocli commands, depends on `core` + `reporting`). Repository interfaces live in
`core`; tests use in-memory stubs since the MySQL `storage` module is out of scope for these two tasks.

**Tech Stack:** Java 17, Gradle multi-module, Apache ECharts 5.4.3 (bundled inline via Gradle download task), Picocli
4.7.5, JUnit 5

**Beads issues:** `expense-tracker-6yt.1` (ReportGenerator) and `expense-tracker-l7r.7` (categorize --interactive)

---

## File Map

```
expense-tracker/
├── settings.gradle                                      MODIFY
├── build.gradle                                         MODIFY (root → subprojects config)
├── core/
│   ├── build.gradle                                     CREATE
│   └── src/main/java/org/example/core/
│       ├── model/
│       │   ├── TransactionType.java                     CREATE
│       │   ├── AccountType.java                         CREATE
│       │   ├── EmailSource.java                         CREATE
│       │   ├── CategoryRule.java                        CREATE
│       │   ├── Category.java                            CREATE
│       │   ├── Transaction.java                         CREATE
│       │   └── TransactionFilter.java                   CREATE
│       └── repository/
│           ├── TransactionRepository.java               CREATE
│           └── CategoryRepository.java                  CREATE
├── reporting/
│   ├── build.gradle                                     CREATE (includes ECharts download task)
│   └── src/
│       ├── main/java/org/example/reporting/
│       │   ├── ReportDataModel.java                     CREATE
│       │   └── ReportGenerator.java                     CREATE
│       ├── main/resources/
│       │   └── echarts.min.js                           DOWNLOADED by Gradle task
│       └── test/java/org/example/reporting/
│           ├── InMemoryTransactionRepository.java       CREATE
│           ├── TransactionFixtures.java                 CREATE
│           └── ReportGeneratorTest.java                 CREATE
└── cli/
    ├── build.gradle                                     CREATE
    └── src/
        ├── main/java/org/example/cli/
        │   ├── Main.java                                MODIFY (move from src/)
        │   ├── MainCommand.java                         CREATE
        │   └── CategorizeCommand.java                   CREATE
        └── test/java/org/example/cli/
            ├── InMemoryTransactionRepository.java       CREATE
            ├── InMemoryCategoryRepository.java          CREATE
            ├── TransactionFixtures.java                 CREATE
            └── CategorizeCommandTest.java               CREATE
```

---

### Task 1: Multi-module Gradle setup

**Files:**

- Modify: `settings.gradle`
- Modify: `build.gradle`
- Create: `core/build.gradle`
- Create: `reporting/build.gradle`
- Create: `cli/build.gradle`
- Move: `src/` → `cli/src/`

- [ ] **Step 1: Update settings.gradle**

Replace the entire contents of `settings.gradle`:

```groovy
rootProject.name = 'expense-tracker'
include 'core', 'reporting', 'cli'
```

- [ ] **Step 2: Refactor root build.gradle**

Replace the entire contents of `build.gradle`:

```groovy
subprojects {
    apply plugin: 'java'

    group = 'org.example'
    version = '1.0-SNAPSHOT'
    java.sourceCompatibility = JavaVersion.VERSION_17

    repositories {
        mavenCentral()
    }

    dependencies {
        testImplementation platform('org.junit:junit-bom:6.0.0')
        testImplementation 'org.junit.jupiter:junit-jupiter'
        testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
    }

    test {
        useJUnitPlatform()
    }
}
```

- [ ] **Step 3: Create core/build.gradle**

```groovy
// No external dependencies — only what the root subprojects block provides
```

- [ ] **Step 4: Create reporting/build.gradle**

```groovy
def echartsVersion = '5.4.3'
def echartsFile = file('src/main/resources/echarts.min.js')

tasks.register('downloadECharts') {
    outputs.file(echartsFile)
    onlyIf { !echartsFile.exists() }
    doLast {
        echartsFile.parentFile.mkdirs()
        new URL("https://cdn.jsdelivr.net/npm/echarts@${echartsVersion}/dist/echarts.min.js")
            .withInputStream { is -> echartsFile.bytes = is.bytes }
    }
}

processResources.dependsOn downloadECharts

dependencies {
    implementation project(':core')
}
```

- [ ] **Step 5: Create cli/build.gradle**

```groovy
dependencies {
    implementation project(':core')
    implementation project(':reporting')
    implementation 'info.picocli:picocli:4.7.5'
}
```

- [ ] **Step 6: Move existing source into cli module**

```bash
mkdir -p cli/src/main/java/org/example/cli
cp -f src/main/java/org/example/Main.java cli/src/main/java/org/example/cli/Main.java
rm -rf src
```

- [ ] **Step 7: Fix package in Main.java**

In `cli/src/main/java/org/example/cli/Main.java`, change the first line from:

```java
package org.example;
```

to:

```java
package org.example.cli;
```

- [ ] **Step 8: Verify build**

```bash
./gradlew build
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 9: Claim beads issues and commit**

```bash
bd update expense-tracker-6yt.1 --claim
bd update expense-tracker-l7r.7 --claim
git add settings.gradle build.gradle core/build.gradle reporting/build.gradle cli/build.gradle cli/src/
git commit -m "chore: set up multi-module Gradle project (core, reporting, cli)"
```

---

### Task 2: Core domain models

**Files:**

- Create: `core/src/main/java/org/example/core/model/TransactionType.java`
- Create: `core/src/main/java/org/example/core/model/AccountType.java`
- Create: `core/src/main/java/org/example/core/model/EmailSource.java`
- Create: `core/src/main/java/org/example/core/model/CategoryRule.java`
- Create: `core/src/main/java/org/example/core/model/Category.java`
- Create: `core/src/main/java/org/example/core/model/Transaction.java`
- Create: `core/src/main/java/org/example/core/model/TransactionFilter.java`

- [ ] **Step 1: Create TransactionType**

`core/src/main/java/org/example/core/model/TransactionType.java`:

```java
package org.example.core.model;

public enum TransactionType { DEBIT, CREDIT }
```

- [ ] **Step 2: Create AccountType**

`core/src/main/java/org/example/core/model/AccountType.java`:

```java
package org.example.core.model;

public enum AccountType { BANK, CREDIT_CARD, WALLET }
```

- [ ] **Step 3: Create EmailSource**

`core/src/main/java/org/example/core/model/EmailSource.java`:

```java
package org.example.core.model;

import java.util.UUID;

public record EmailSource(UUID id, Provider provider, String emailAddress, String displayName, String configJson) {

    public enum Provider { GMAIL, IMAP }
}
```

- [ ] **Step 4: Create CategoryRule**

`core/src/main/java/org/example/core/model/CategoryRule.java`:

```java
package org.example.core.model;

import java.util.UUID;

public record CategoryRule(UUID id, UUID categoryId, MatchType matchType, String pattern, String subCategory, int priority) {

    public enum MatchType { SENDER, MERCHANT, KEYWORD }
}
```

- [ ] **Step 5: Create Category**

`core/src/main/java/org/example/core/model/Category.java`:

```java
package org.example.core.model;

import java.util.List;
import java.util.UUID;

public record Category(UUID id, String name, boolean isSystem, int displayOrder, List<CategoryRule> rules) {}
```

- [ ] **Step 6: Create Transaction**

`core/src/main/java/org/example/core/model/Transaction.java`:

```java
package org.example.core.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record Transaction(
    UUID id,
    String messageId,
    EmailSource emailSource,
    BigDecimal amount,
    String currency,
    TransactionType type,
    AccountType accountType,
    String merchant,
    String description,
    Instant transactedAt,
    Category category,
    String subCategory,
    Map<String, String> metadata,
    String rawEmailSubject,
    Instant createdAt
) {}
```

- [ ] **Step 7: Create TransactionFilter**

`core/src/main/java/org/example/core/model/TransactionFilter.java`:

```java
package org.example.core.model;

public record TransactionFilter(String categoryId, TransactionType type, AccountType accountType) {

    public static TransactionFilter all() {
        return new TransactionFilter(null, null, null);
    }
}
```

- [ ] **Step 8: Compile to verify**

```bash
./gradlew :core:compileJava
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 9: Commit**

```bash
git add core/src/
git commit -m "feat(core): add domain model records (Transaction, Category, enums, TransactionFilter)"
```

---

### Task 3: Core repository interfaces

**Files:**

- Create: `core/src/main/java/org/example/core/repository/TransactionRepository.java`
- Create: `core/src/main/java/org/example/core/repository/CategoryRepository.java`

- [ ] **Step 1: Create TransactionRepository**

`core/src/main/java/org/example/core/repository/TransactionRepository.java`:

```java
package org.example.core.repository;

import org.example.core.model.Transaction;
import org.example.core.model.TransactionFilter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TransactionRepository {
    void saveAll(List<Transaction> transactions);
    boolean existsByMessageId(String messageId);
    List<Transaction> findByDateRange(Instant from, Instant to, TransactionFilter filter);
    void updateCategory(UUID id, String categoryId, String subCategory);
}
```

- [ ] **Step 2: Create CategoryRepository**

`core/src/main/java/org/example/core/repository/CategoryRepository.java`:

```java
package org.example.core.repository;

import org.example.core.model.Category;
import org.example.core.model.CategoryRule;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository {
    List<Category> findAll();
    void save(Category category);
    void saveRule(CategoryRule rule);
    Optional<Category> findByName(String name);
}
```

- [ ] **Step 3: Compile**

```bash
./gradlew :core:compileJava
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

```bash
git add core/src/main/java/org/example/core/repository/
git commit -m "feat(core): add TransactionRepository and CategoryRepository interfaces"
```

---

### Task 4: ReportDataModel + ReportGenerator test infrastructure

**Files:**

- Create: `reporting/src/main/java/org/example/reporting/ReportDataModel.java`
- Create: `reporting/src/test/java/org/example/reporting/InMemoryTransactionRepository.java`
- Create: `reporting/src/test/java/org/example/reporting/TransactionFixtures.java`
- Create: `reporting/src/test/java/org/example/reporting/ReportGeneratorTest.java`

- [ ] **Step 1: Create ReportDataModel**

`reporting/src/main/java/org/example/reporting/ReportDataModel.java`:

```java
package org.example.reporting;

import org.example.core.model.AccountType;
import org.example.core.model.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Immutable snapshot of all data needed to render the expense report.
 * byAccountType values: [0]=totalDebit, [1]=totalCredit.
 * monthlyTrend values:  [0]=debit, [1]=credit for that "yyyy-MM" key.
 */
public record ReportDataModel(
    Instant from,
    Instant to,
    BigDecimal totalDebit,
    BigDecimal totalCredit,
    BigDecimal netCashflow,
    int transactionCount,
    Map<AccountType, BigDecimal[]> byAccountType,
    Map<String, BigDecimal[]> monthlyTrend,
    Map<String, BigDecimal> categoryBreakdown,
    List<Map.Entry<String, BigDecimal>> topMerchants,
    Map<String, BigDecimal> investmentMonthly,
    List<Transaction> transactions
) {}
```

- [ ] **Step 2: Create InMemoryTransactionRepository (test helper)**

`reporting/src/test/java/org/example/reporting/InMemoryTransactionRepository.java`:

```java
package org.example.reporting;

import org.example.core.model.Transaction;
import org.example.core.model.TransactionFilter;
import org.example.core.repository.TransactionRepository;

import java.time.Instant;
import java.util.*;

class InMemoryTransactionRepository implements TransactionRepository {

    private final List<Transaction> transactions = new ArrayList<>();
    private UUID lastUpdatedId;
    private String lastUpdatedCategoryId;
    private String lastUpdatedSubCategory;

    void add(Transaction... txns) {
        transactions.addAll(Arrays.asList(txns));
    }

    UUID getLastUpdatedId() { return lastUpdatedId; }
    String getLastUpdatedCategoryId() { return lastUpdatedCategoryId; }
    String getLastUpdatedSubCategory() { return lastUpdatedSubCategory; }

    @Override
    public void saveAll(List<Transaction> t) { transactions.addAll(t); }

    @Override
    public boolean existsByMessageId(String id) {
        return transactions.stream().anyMatch(t -> t.messageId().equals(id));
    }

    @Override
    public List<Transaction> findByDateRange(Instant from, Instant to, TransactionFilter filter) {
        return transactions.stream()
            .filter(t -> !t.transactedAt().isBefore(from) && !t.transactedAt().isAfter(to))
            .toList();
    }

    @Override
    public void updateCategory(UUID id, String categoryId, String subCategory) {
        this.lastUpdatedId = id;
        this.lastUpdatedCategoryId = categoryId;
        this.lastUpdatedSubCategory = subCategory;
    }
}
```

- [ ] **Step 3: Create TransactionFixtures (test helper)**

`reporting/src/test/java/org/example/reporting/TransactionFixtures.java`:

```java
package org.example.reporting;

import org.example.core.model.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

class TransactionFixtures {

    static Transaction debit(String amount, String merchant, Instant date) {
        return new Transaction(UUID.randomUUID(), UUID.randomUUID().toString(),
            emailSource(), new BigDecimal(amount), "INR", TransactionType.DEBIT,
            AccountType.BANK, merchant, "purchase", date,
            null, null, Map.of(), "Alert", Instant.now());
    }

    static Transaction debitWithCategory(String amount, Category category, Instant date) {
        return new Transaction(UUID.randomUUID(), UUID.randomUUID().toString(),
            emailSource(), new BigDecimal(amount), "INR", TransactionType.DEBIT,
            AccountType.BANK, null, "purchase", date,
            category, null, Map.of(), "Alert", Instant.now());
    }

    static Transaction credit(String amount, Instant date) {
        return new Transaction(UUID.randomUUID(), UUID.randomUUID().toString(),
            emailSource(), new BigDecimal(amount), "INR", TransactionType.CREDIT,
            AccountType.BANK, null, "refund", date,
            null, null, Map.of(), "Alert", Instant.now());
    }

    static Category category(String name) {
        return new Category(UUID.randomUUID(), name, true, 1, List.of());
    }

    private static EmailSource emailSource() {
        return new EmailSource(UUID.randomUUID(), EmailSource.Provider.GMAIL,
            "test@gmail.com", "Test Account", "{}");
    }
}
```

- [ ] **Step 4: Write failing tests**

`reporting/src/test/java/org/example/reporting/ReportGeneratorTest.java`:

```java
package org.example.reporting;

import org.example.core.model.Category;
import org.example.core.model.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportGeneratorTest {

    private static final Instant FROM = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant TO   = Instant.parse("2026-01-31T23:59:59Z");
    private static final Instant JAN15 = Instant.parse("2026-01-15T10:00:00Z");

    private ReportGenerator generator;
    private InMemoryTransactionRepository repository;

    @BeforeEach
    void setup() {
        repository = new InMemoryTransactionRepository();
        generator = new ReportGenerator(repository);
    }

    @Test
    void buildDataModel_sumsTotalsCorrectly() {
        List<Transaction> txns = List.of(
            TransactionFixtures.debit("100.00", "Swiggy", JAN15),
            TransactionFixtures.credit("200.00", JAN15)
        );

        ReportDataModel model = generator.buildDataModel(txns, FROM, TO);

        assertEquals(new BigDecimal("100.00"), model.totalDebit());
        assertEquals(new BigDecimal("200.00"), model.totalCredit());
        assertEquals(new BigDecimal("100.00"), model.netCashflow());
        assertEquals(2, model.transactionCount());
    }

    @Test
    void buildDataModel_groupsByMonth() {
        Instant feb10 = Instant.parse("2026-02-10T10:00:00Z");
        List<Transaction> txns = List.of(
            TransactionFixtures.debit("50.00", "A", JAN15),
            TransactionFixtures.debit("75.00", "B", feb10)
        );

        ReportDataModel model = generator.buildDataModel(txns, FROM, Instant.parse("2026-02-28T23:59:59Z"));

        assertTrue(model.monthlyTrend().containsKey("2026-01"), "should have Jan");
        assertTrue(model.monthlyTrend().containsKey("2026-02"), "should have Feb");
        assertEquals(new BigDecimal("50.00"), model.monthlyTrend().get("2026-01")[0]);
        assertEquals(new BigDecimal("75.00"), model.monthlyTrend().get("2026-02")[0]);
    }

    @Test
    void buildDataModel_aggregatesCategoryBreakdown() {
        Category food   = TransactionFixtures.category("Food & Dining");
        Category travel = TransactionFixtures.category("Travel");
        List<Transaction> txns = List.of(
            TransactionFixtures.debitWithCategory("100.00", food, JAN15),
            TransactionFixtures.debitWithCategory("50.00",  food, JAN15),
            TransactionFixtures.debitWithCategory("200.00", travel, JAN15)
        );

        ReportDataModel model = generator.buildDataModel(txns, FROM, TO);

        assertEquals(new BigDecimal("150.00"), model.categoryBreakdown().get("Food & Dining"));
        assertEquals(new BigDecimal("200.00"), model.categoryBreakdown().get("Travel"));
    }

    @Test
    void buildDataModel_topMerchantsAreTop10ByAmountDescending() {
        List<Transaction> txns = new ArrayList<>();
        for (int i = 1; i <= 15; i++) {
            txns.add(TransactionFixtures.debit(String.valueOf(i * 10), "Merchant" + i, JAN15));
        }

        ReportDataModel model = generator.buildDataModel(txns, FROM, TO);

        assertEquals(10, model.topMerchants().size());
        assertEquals("Merchant15", model.topMerchants().get(0).getKey());
    }

    @Test
    void generate_writesValidHtmlWithEchartsAndData() throws Exception {
        repository.add(TransactionFixtures.debit("100.00", "Swiggy", JAN15));
        Path out = Files.createTempFile("report-test", ".html");
        try {
            generator.generate(FROM, TO, out);
            String html = Files.readString(out);
            assertTrue(html.startsWith("<!DOCTYPE html>"), "should be valid HTML doc");
            assertTrue(html.contains("echarts"),      "should contain ECharts JS");
            assertTrue(html.contains("REPORT_DATA"),  "should embed report data");
            assertTrue(html.contains("100"),          "should contain the transaction amount");
        } finally {
            Files.deleteIfExists(out);
        }
    }
}
```

- [ ] **Step 5: Run to confirm fail (ReportGenerator doesn't exist yet)**

```bash
./gradlew :reporting:test 2>&1 | head -20
```

Expected: `FAILED` — compilation error "cannot find symbol: class ReportGenerator"

---

### Task 5: Implement ReportGenerator

**Files:**

- Create: `reporting/src/main/java/org/example/reporting/ReportGenerator.java`

- [ ] **Step 1: Create ReportGenerator**

`reporting/src/main/java/org/example/reporting/ReportGenerator.java`:

```java
package org.example.reporting;

import org.example.core.model.AccountType;
import org.example.core.model.Transaction;
import org.example.core.model.TransactionFilter;
import org.example.core.model.TransactionType;
import org.example.core.repository.TransactionRepository;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class ReportGenerator {

    private static final DateTimeFormatter MONTH_FMT =
        DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneId.systemDefault());

    private final TransactionRepository transactionRepository;

    public ReportGenerator(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public Path generate(Instant from, Instant to, Path outputPath) throws Exception {
        List<Transaction> transactions = transactionRepository.findByDateRange(from, to, TransactionFilter.all());
        ReportDataModel model = buildDataModel(transactions, from, to);
        Files.writeString(outputPath, buildHtml(model), StandardCharsets.UTF_8);
        return outputPath;
    }

    ReportDataModel buildDataModel(List<Transaction> txns, Instant from, Instant to) {
        BigDecimal totalDebit = txns.stream()
            .filter(t -> t.type() == TransactionType.DEBIT)
            .map(Transaction::amount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCredit = txns.stream()
            .filter(t -> t.type() == TransactionType.CREDIT)
            .map(Transaction::amount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<AccountType, BigDecimal[]> byAccountType = new LinkedHashMap<>();
        for (AccountType at : AccountType.values()) {
            BigDecimal debit = txns.stream()
                .filter(t -> t.accountType() == at && t.type() == TransactionType.DEBIT)
                .map(Transaction::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal credit = txns.stream()
                .filter(t -> t.accountType() == at && t.type() == TransactionType.CREDIT)
                .map(Transaction::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            byAccountType.put(at, new BigDecimal[]{debit, credit});
        }

        Map<String, BigDecimal[]> monthlyTrend = new TreeMap<>();
        for (Transaction t : txns) {
            String month = MONTH_FMT.format(t.transactedAt());
            monthlyTrend.computeIfAbsent(month, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            if (t.type() == TransactionType.DEBIT) {
                monthlyTrend.get(month)[0] = monthlyTrend.get(month)[0].add(t.amount());
            } else {
                monthlyTrend.get(month)[1] = monthlyTrend.get(month)[1].add(t.amount());
            }
        }

        Map<String, BigDecimal> categoryBreakdown = new LinkedHashMap<>();
        txns.stream()
            .filter(t -> t.type() == TransactionType.DEBIT && t.category() != null)
            .forEach(t -> categoryBreakdown.merge(t.category().name(), t.amount(), BigDecimal::add));

        Map<String, BigDecimal> merchantTotals = new LinkedHashMap<>();
        txns.stream()
            .filter(t -> t.type() == TransactionType.DEBIT && t.merchant() != null)
            .forEach(t -> merchantTotals.merge(t.merchant(), t.amount(), BigDecimal::add));
        List<Map.Entry<String, BigDecimal>> topMerchants = merchantTotals.entrySet().stream()
            .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
            .limit(10)
            .collect(Collectors.toList());

        Map<String, BigDecimal> investmentMonthly = new TreeMap<>();
        txns.stream()
            .filter(t -> t.category() != null
                && "Investments".equals(t.category().name())
                && t.type() == TransactionType.DEBIT)
            .forEach(t -> investmentMonthly.merge(
                MONTH_FMT.format(t.transactedAt()), t.amount(), BigDecimal::add));

        return new ReportDataModel(from, to, totalDebit, totalCredit,
            totalCredit.subtract(totalDebit), txns.size(),
            byAccountType, monthlyTrend, categoryBreakdown,
            topMerchants, investmentMonthly, txns);
    }

    String buildHtml(ReportDataModel model) throws Exception {
        String echarts = loadECharts();
        String dataJson = buildDataJson(model);
        return "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n"
            + "  <meta charset=\"UTF-8\">\n"
            + "  <meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">\n"
            + "  <title>Expense Report</title>\n"
            + "  <style>" + CSS + "</style>\n"
            + "</head>\n<body>\n"
            + "<div id=\"app\">\n"
            + "  <div id=\"summary-header\"></div>\n"
            + "  <div id=\"trend-chart\"     style=\"height:400px\"></div>\n"
            + "  <div id=\"category-chart\"  style=\"height:400px\"></div>\n"
            + "  <div id=\"account-chart\"   style=\"height:400px\"></div>\n"
            + "  <div id=\"merchant-chart\"  style=\"height:400px\"></div>\n"
            + "  <div id=\"investment-chart\" style=\"height:400px\"></div>\n"
            + "  <div id=\"transaction-table\"></div>\n"
            + "</div>\n"
            + "<script>" + echarts + "</script>\n"
            + "<script>const REPORT_DATA=" + dataJson + ";</script>\n"
            + "<script>" + INIT_SCRIPT + "</script>\n"
            + "</body>\n</html>";
    }

    private String loadECharts() throws Exception {
        try (var is = getClass().getResourceAsStream("/echarts.min.js")) {
            if (is == null) throw new IllegalStateException("echarts.min.js not found in classpath — run ./gradlew :reporting:processResources");
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String buildDataJson(ReportDataModel m) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"totalDebit\":").append(m.totalDebit()).append(",");
        sb.append("\"totalCredit\":").append(m.totalCredit()).append(",");
        sb.append("\"netCashflow\":").append(m.netCashflow()).append(",");
        sb.append("\"transactionCount\":").append(m.transactionCount()).append(",");

        sb.append("\"monthlyTrend\":{");
        boolean first = true;
        for (var e : m.monthlyTrend().entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(e.getKey()).append("\":[")
              .append(e.getValue()[0]).append(",").append(e.getValue()[1]).append("]");
        }
        sb.append("},");

        sb.append("\"categoryBreakdown\":{");
        first = true;
        for (var e : m.categoryBreakdown().entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escape(e.getKey())).append("\":").append(e.getValue());
        }
        sb.append("},");

        sb.append("\"topMerchants\":[");
        first = true;
        for (var e : m.topMerchants()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("{\"name\":\"").append(escape(e.getKey()))
              .append("\",\"amount\":").append(e.getValue()).append("}");
        }
        sb.append("],");

        sb.append("\"investmentMonthly\":{");
        first = true;
        for (var e : m.investmentMonthly().entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(e.getKey()).append("\":").append(e.getValue());
        }
        sb.append("},");

        sb.append("\"transactions\":[");
        first = true;
        for (Transaction t : m.transactions()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("{")
              .append("\"id\":\"").append(t.id()).append("\",")
              .append("\"amount\":").append(t.amount()).append(",")
              .append("\"type\":\"").append(t.type()).append("\",")
              .append("\"accountType\":\"").append(t.accountType()).append("\",")
              .append("\"merchant\":").append(t.merchant() == null ? "null" : "\"" + escape(t.merchant()) + "\"").append(",")
              .append("\"description\":\"").append(escape(t.description())).append("\",")
              .append("\"transactedAt\":\"").append(t.transactedAt()).append("\",")
              .append("\"category\":").append(t.category() == null ? "null" : "\"" + escape(t.category().name()) + "\"").append(",")
              .append("\"subCategory\":").append(t.subCategory() == null ? "null" : "\"" + escape(t.subCategory()) + "\"")
              .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private static final String CSS =
        "body{font-family:sans-serif;margin:0;padding:16px;background:#f5f5f5}"
        + "#app{max-width:1200px;margin:0 auto}"
        + "#summary-header{display:flex;gap:16px;flex-wrap:wrap;margin-bottom:24px}"
        + ".card{background:#fff;border-radius:8px;padding:16px;flex:1;min-width:140px;box-shadow:0 1px 3px rgba(0,0,0,.1)}"
        + ".card .label{font-size:12px;color:#666;text-transform:uppercase}"
        + ".card .value{font-size:24px;font-weight:bold;margin-top:4px}"
        + "[id$='-chart']{background:#fff;border-radius:8px;margin-bottom:24px;padding:16px;box-shadow:0 1px 3px rgba(0,0,0,.1)}"
        + "#transaction-table{background:#fff;border-radius:8px;padding:16px;box-shadow:0 1px 3px rgba(0,0,0,.1)}"
        + "table{width:100%;border-collapse:collapse}"
        + "th,td{text-align:left;padding:8px 12px;border-bottom:1px solid #eee}"
        + "th{font-weight:600;color:#333}";

    private static final String INIT_SCRIPT =
        "function fmt(n){return'₹'+Number(n).toLocaleString('en-IN',{minimumFractionDigits:2,maximumFractionDigits:2})}"
        + "var d=REPORT_DATA;"
        + "document.getElementById('summary-header').innerHTML="
        + "'<div class=\"card\"><div class=\"label\">Total Spend</div><div class=\"value\" style=\"color:#e53e3e\">'+fmt(d.totalDebit)+'</div></div>'"
        + "+'<div class=\"card\"><div class=\"label\">Total Income</div><div class=\"value\" style=\"color:#38a169\">'+fmt(d.totalCredit)+'</div></div>'"
        + "+'<div class=\"card\"><div class=\"label\">Net Cashflow</div><div class=\"value\" style=\"color:'+(d.netCashflow>=0?'#38a169':'#e53e3e')+'\">'+fmt(d.netCashflow)+'</div></div>'"
        + "+'<div class=\"card\"><div class=\"label\">Transactions</div><div class=\"value\">'+d.transactionCount+'</div></div>';"
        + "document.getElementById('transaction-table').innerHTML="
        + "'<h3>Transactions</h3><table><thead><tr><th>Date</th><th>Merchant</th><th>Description</th><th>Category</th><th style=\"text-align:right\">Amount</th></tr></thead><tbody>'"
        + "+d.transactions.map(function(t){"
        + "return'<tr><td>'+t.transactedAt.substring(0,10)+'</td>'"
        + "+'<td>'+(t.merchant||'—')+'</td>'"
        + "+'<td>'+t.description+'</td>'"
        + "+'<td>'+(t.category||'—')+'</td>'"
        + "+'<td style=\"text-align:right;color:'+(t.type==='DEBIT'?'#e53e3e':'#38a169')+'\">'+fmt(t.amount)+'</td></tr>';}).join('')"
        + "+'</tbody></table>';";
}
```

- [ ] **Step 2: Run reporting tests**

```bash
./gradlew :reporting:test
```

Expected: `BUILD SUCCESSFUL` — all 5 tests pass

- [ ] **Step 3: Commit**

```bash
git add reporting/src/
git commit -m "feat(reporting): implement ReportGenerator with ECharts inline HTML output (expense-tracker-6yt.1)"
```

---

### Task 6: CLI Picocli wiring + CategorizeCommand test infrastructure

**Files:**

- Create: `cli/src/main/java/org/example/cli/MainCommand.java`
- Modify: `cli/src/main/java/org/example/cli/Main.java`
- Create: `cli/src/test/java/org/example/cli/InMemoryTransactionRepository.java`
- Create: `cli/src/test/java/org/example/cli/InMemoryCategoryRepository.java`
- Create: `cli/src/test/java/org/example/cli/TransactionFixtures.java`
- Create: `cli/src/test/java/org/example/cli/CategorizeCommandTest.java`

- [ ] **Step 1: Create MainCommand**

`cli/src/main/java/org/example/cli/MainCommand.java`:

```java
package org.example.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(
    name = "expense-tracker",
    mixinStandardHelpOptions = true,
    version = "1.0",
    description = "Personal expense tracker",
    subcommands = { CategorizeCommand.class }
)
public class MainCommand implements Runnable {
    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }
}
```

- [ ] **Step 2: Update Main.java**

Replace `cli/src/main/java/org/example/cli/Main.java` contents:

```java
package org.example.cli;

import picocli.CommandLine;

public class Main {
    public static void main(String[] args) {
        System.exit(new CommandLine(new MainCommand()).execute(args));
    }
}
```

- [ ] **Step 3: Create test InMemoryTransactionRepository**

`cli/src/test/java/org/example/cli/InMemoryTransactionRepository.java`:

```java
package org.example.cli;

import org.example.core.model.Transaction;
import org.example.core.model.TransactionFilter;
import org.example.core.repository.TransactionRepository;

import java.time.Instant;
import java.util.*;

class InMemoryTransactionRepository implements TransactionRepository {

    private final List<Transaction> transactions = new ArrayList<>();
    private UUID lastUpdatedId;
    private String lastUpdatedCategoryId;
    private String lastUpdatedSubCategory;

    void add(Transaction... txns) { transactions.addAll(Arrays.asList(txns)); }

    UUID getLastUpdatedId() { return lastUpdatedId; }
    String getLastUpdatedCategoryId() { return lastUpdatedCategoryId; }
    String getLastUpdatedSubCategory() { return lastUpdatedSubCategory; }

    @Override public void saveAll(List<Transaction> t) { transactions.addAll(t); }

    @Override public boolean existsByMessageId(String id) {
        return transactions.stream().anyMatch(t -> t.messageId().equals(id));
    }

    @Override public List<Transaction> findByDateRange(Instant from, Instant to, TransactionFilter f) {
        return Collections.unmodifiableList(transactions);
    }

    @Override public void updateCategory(UUID id, String categoryId, String subCategory) {
        this.lastUpdatedId = id;
        this.lastUpdatedCategoryId = categoryId;
        this.lastUpdatedSubCategory = subCategory;
    }
}
```

- [ ] **Step 4: Create test InMemoryCategoryRepository**

`cli/src/test/java/org/example/cli/InMemoryCategoryRepository.java`:

```java
package org.example.cli;

import org.example.core.model.Category;
import org.example.core.model.CategoryRule;
import org.example.core.repository.CategoryRepository;

import java.util.*;

class InMemoryCategoryRepository implements CategoryRepository {

    private final List<Category> categories = new ArrayList<>();

    void add(Category... cats) { categories.addAll(Arrays.asList(cats)); }

    @Override public List<Category> findAll() { return Collections.unmodifiableList(categories); }
    @Override public void save(Category c) { categories.add(c); }
    @Override public void saveRule(CategoryRule r) {}
    @Override public Optional<Category> findByName(String name) {
        return categories.stream().filter(c -> c.name().equals(name)).findFirst();
    }
}
```

- [ ] **Step 5: Create test TransactionFixtures**

`cli/src/test/java/org/example/cli/TransactionFixtures.java`:

```java
package org.example.cli;

import org.example.core.model.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

class TransactionFixtures {

    static Transaction withMerchant(UUID id, String merchant) {
        return txn(id, "100.00", merchant, Instant.parse("2026-01-15T10:00:00Z"));
    }

    static Transaction withAmount(UUID id, String amount) {
        return txn(id, amount, "TestMerchant", Instant.parse("2026-01-15T10:00:00Z"));
    }

    static Transaction onDate(UUID id, Instant date) {
        return txn(id, "100.00", "TestMerchant", date);
    }

    static Category category(String name) {
        return new Category(UUID.randomUUID(), name, true, 1, List.of());
    }

    private static Transaction txn(UUID id, String amount, String merchant, Instant date) {
        return new Transaction(id, UUID.randomUUID().toString(),
            new EmailSource(UUID.randomUUID(), EmailSource.Provider.GMAIL, "test@gmail.com", "Test", "{}"),
            new BigDecimal(amount), "INR", TransactionType.DEBIT, AccountType.BANK,
            merchant, "purchase", date, null, null, Map.of(), "Alert", Instant.now());
    }
}
```

- [ ] **Step 6: Write failing tests**

`cli/src/test/java/org/example/cli/CategorizeCommandTest.java`:

```java
package org.example.cli;

import org.example.core.model.Category;
import org.example.core.model.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.Instant;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CategorizeCommandTest {

    private InMemoryTransactionRepository txnRepo;
    private InMemoryCategoryRepository catRepo;

    @BeforeEach
    void setup() {
        txnRepo = new InMemoryTransactionRepository();
        catRepo = new InMemoryCategoryRepository();
    }

    // --- fuzzySearch unit tests ---

    @Test
    void fuzzySearch_matchesByMerchantCaseInsensitive() {
        var cmd = new CategorizeCommand(txnRepo, catRepo, new Scanner(""), true);
        Transaction t = TransactionFixtures.withMerchant(UUID.randomUUID(), "Swiggy Food");

        assertEquals(1, cmd.fuzzySearch(List.of(t), "swiggy").size());
        assertEquals(1, cmd.fuzzySearch(List.of(t), "SWIGGY").size());
    }

    @Test
    void fuzzySearch_matchesByAmount() {
        var cmd = new CategorizeCommand(txnRepo, catRepo, new Scanner(""), true);
        Transaction t = TransactionFixtures.withAmount(UUID.randomUUID(), "500.00");

        assertEquals(1, cmd.fuzzySearch(List.of(t), "500").size());
    }

    @Test
    void fuzzySearch_matchesByDate() {
        var cmd = new CategorizeCommand(txnRepo, catRepo, new Scanner(""), true);
        Transaction t = TransactionFixtures.onDate(UUID.randomUUID(), Instant.parse("2026-03-15T10:00:00Z"));

        assertEquals(1, cmd.fuzzySearch(List.of(t), "2026-03").size());
    }

    @Test
    void fuzzySearch_noMatchReturnsEmpty() {
        var cmd = new CategorizeCommand(txnRepo, catRepo, new Scanner(""), true);
        Transaction t = TransactionFixtures.withMerchant(UUID.randomUUID(), "Swiggy");

        assertTrue(cmd.fuzzySearch(List.of(t), "zzznomatch").isEmpty());
    }

    // --- interactive flow tests ---

    @Test
    void interactive_updatesTransactionCategoryAndNullSubcategoryWhenBlank() {
        UUID txnId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        txnRepo.add(TransactionFixtures.withMerchant(txnId, "Swiggy"));
        catRepo.add(new Category(catId, "Food & Dining", true, 1, List.of()));

        // search "swiggy" → select txn #1 → select category #1 → blank subcategory
        var scanner = new Scanner("swiggy\n1\n1\n\n");
        var cmd = new CategorizeCommand(txnRepo, catRepo, scanner, true);

        assertEquals(0, cmd.call());
        assertEquals(catId.toString(), txnRepo.getLastUpdatedCategoryId());
        assertNull(txnRepo.getLastUpdatedSubCategory());
    }

    @Test
    void interactive_setsSubcategoryWhenProvided() {
        UUID txnId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        txnRepo.add(TransactionFixtures.withMerchant(txnId, "Amazon"));
        catRepo.add(new Category(catId, "Shopping", true, 2, List.of()));

        // search "amazon" → #1 → category #1 → subcategory "Electronics"
        var scanner = new Scanner("amazon\n1\n1\nElectronics\n");
        var cmd = new CategorizeCommand(txnRepo, catRepo, scanner, true);

        assertEquals(0, cmd.call());
        assertEquals("Electronics", txnRepo.getLastUpdatedSubCategory());
    }

    @Test
    void interactive_noMatchesPrintsMessageAndExitsCleanly() {
        var out = new ByteArrayOutputStream();
        System.setOut(new PrintStream(out));
        try {
            var scanner = new Scanner("zzznomatch\n");
            var cmd = new CategorizeCommand(txnRepo, catRepo, scanner, true);

            assertEquals(0, cmd.call());
            assertTrue(out.toString().contains("No transactions found"));
        } finally {
            System.setOut(System.out);
        }
    }

    @Test
    void interactive_selectionZeroExitsCleanly() {
        txnRepo.add(TransactionFixtures.withMerchant(UUID.randomUUID(), "Swiggy"));
        catRepo.add(TransactionFixtures.category("Food & Dining"));

        // search → select 0 to exit
        var scanner = new Scanner("swiggy\n0\n");
        var cmd = new CategorizeCommand(txnRepo, catRepo, scanner, true);

        assertEquals(0, cmd.call());
        assertNull(txnRepo.getLastUpdatedCategoryId(), "should not have updated anything");
    }
}
```

- [ ] **Step 7: Run to confirm fail**

```bash
./gradlew :cli:test --tests CategorizeCommandTest 2>&1 | head -20
```

Expected: `FAILED` — compilation error (CategorizeCommand has wrong constructor signature)

---

### Task 7: Implement CategorizeCommand

**Files:**

- Modify: `cli/src/main/java/org/example/cli/CategorizeCommand.java`

- [ ] **Step 1: Replace CategorizeCommand stub with full implementation**

Replace `cli/src/main/java/org/example/cli/CategorizeCommand.java`:

```java
package org.example.cli;

import org.example.core.model.Category;
import org.example.core.model.Transaction;
import org.example.core.model.TransactionFilter;
import org.example.core.repository.CategoryRepository;
import org.example.core.repository.TransactionRepository;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.time.Instant;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

@Command(name = "categorize", mixinStandardHelpOptions = true,
    description = "Categorize transactions manually")
public class CategorizeCommand implements Callable<Integer> {

    @Option(names = "--interactive",
        description = "Fuzzy-search transactions by merchant/amount/date and update category interactively")
    private boolean interactive;

    @Option(names = "--id", description = "Transaction UUID to categorize")
    private String id;

    @Option(names = "--category", description = "Category name to assign")
    private String category;

    @Option(names = {"--sub-category", "--subcategory"}, description = "Subcategory to assign")
    private String subCategory;

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final Scanner scanner;

    /** Production constructor. Wire real repos in Main via a CommandLine.IFactory. */
    public CategorizeCommand(TransactionRepository transactionRepository,
                              CategoryRepository categoryRepository,
                              Scanner scanner) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.scanner = scanner;
    }

    /** Test constructor — also sets the interactive flag directly. */
    CategorizeCommand(TransactionRepository transactionRepository,
                      CategoryRepository categoryRepository,
                      Scanner scanner,
                      boolean interactive) {
        this(transactionRepository, categoryRepository, scanner);
        this.interactive = interactive;
    }

    @Override
    public Integer call() {
        if (interactive) return runInteractive();
        return runById();
    }

    private int runInteractive() {
        System.out.print("Search (merchant / amount / date): ");
        String query = scanner.nextLine().trim();

        List<Transaction> all = transactionRepository.findByDateRange(
            Instant.EPOCH, Instant.now(), TransactionFilter.all());
        List<Transaction> matches = fuzzySearch(all, query);

        if (matches.isEmpty()) {
            System.out.println("No transactions found.");
            return 0;
        }

        for (int i = 0; i < matches.size(); i++) {
            Transaction t = matches.get(i);
            System.out.printf("%3d. [%s]  %-8s  %-24s  %s%n",
                i + 1,
                t.transactedAt().toString().substring(0, 10),
                t.type(),
                t.merchant() != null ? t.merchant() : "—",
                t.amount().toPlainString());
        }

        System.out.print("\nSelect transaction number (0 to cancel): ");
        int selection;
        try {
            selection = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.err.println("Invalid input.");
            return 1;
        }
        if (selection <= 0 || selection > matches.size()) return 0;
        Transaction selected = matches.get(selection - 1);

        List<Category> categories = categoryRepository.findAll();
        System.out.println("\nCategories:");
        for (int i = 0; i < categories.size(); i++) {
            System.out.printf("  %d. %s%n", i + 1, categories.get(i).name());
        }
        System.out.print("Select category number: ");
        int catIdx;
        try {
            catIdx = Integer.parseInt(scanner.nextLine().trim()) - 1;
        } catch (NumberFormatException e) {
            System.err.println("Invalid input.");
            return 1;
        }
        if (catIdx < 0 || catIdx >= categories.size()) return 0;
        Category selectedCategory = categories.get(catIdx);

        System.out.print("Subcategory (leave blank to skip): ");
        String sub = scanner.nextLine().trim();
        String subCatValue = sub.isEmpty() ? null : sub;

        transactionRepository.updateCategory(
            selected.id(), selectedCategory.id().toString(), subCatValue);
        System.out.printf("Updated to '%s'%s%n",
            selectedCategory.name(),
            subCatValue != null ? " / " + subCatValue : "");
        return 0;
    }

    private int runById() {
        if (id == null || category == null) {
            System.err.println("--id and --category are required (or use --interactive)");
            return 1;
        }
        UUID txnId = UUID.fromString(id);
        Category cat = categoryRepository.findByName(category)
            .orElseThrow(() -> new IllegalArgumentException("Category not found: " + category));
        transactionRepository.updateCategory(txnId, cat.id().toString(), subCategory);
        System.out.printf("Updated transaction %s → '%s'%s%n",
            id, category, subCategory != null ? " / " + subCategory : "");
        return 0;
    }

    /** Package-visible for unit testing. */
    List<Transaction> fuzzySearch(List<Transaction> transactions, String query) {
        String q = query.toLowerCase();
        return transactions.stream()
            .filter(t -> {
                if (t.merchant() != null && t.merchant().toLowerCase().contains(q)) return true;
                if (t.description() != null && t.description().toLowerCase().contains(q)) return true;
                if (t.amount().toPlainString().contains(q)) return true;
                return t.transactedAt().toString().substring(0, 10).contains(q);
            })
            .collect(Collectors.toList());
    }
}
```

- [ ] **Step 2: Run CLI tests**

```bash
./gradlew :cli:test
```

Expected: `BUILD SUCCESSFUL` — all tests pass

- [ ] **Step 3: Run full build**

```bash
./gradlew build
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Close beads issues**

```bash
bd close expense-tracker-6yt.1 expense-tracker-l7r.7
```

- [ ] **Step 5: Commit**

```bash
git add cli/src/
git commit -m "feat(cli): implement CategorizeCommand with --interactive fuzzy search (expense-tracker-l7r.7)"
```

---

## Self-Review Checklist

- [x] **Spec coverage:** TransactionRepository interface matches spec exactly. ReportGenerator queries repo, builds data
  model, writes self-contained HTML with ECharts inline. Categorize --interactive does fuzzy search by
  merchant/amount/date and updates via TransactionRepository.updateCategory.
- [x] **No placeholders:** Every step contains real Java code and real commands.
- [x] **Type consistency:** `TransactionFilter.all()` used throughout. `ReportDataModel` record fields match what
  `buildDataModel` produces. `CategorizeCommand` test constructor matches the one used in tests.
- [x] **ECharts:** Downloaded by Gradle `downloadECharts` task on first build; loaded from classpath at
  `/echarts.min.js` at runtime.
- [x] **Picocli DI note:** `CategorizeCommand` has a public constructor taking repos + Scanner. Wiring to real DB repos
  is deferred to the `storage` module task. Tests bypass Picocli entirely and call `cmd.call()` directly.
