package org.example.reporting;

import org.example.core.domain.Category;
import org.example.core.domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportGeneratorTest {

    private InMemoryTransactionRepository repo;
    private ReportGenerator generator;

    private static Instant jan(int day) {
        return LocalDate.of(2026, 1, day).atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    private static Instant feb(int day) {
        return LocalDate.of(2026, 2, day).atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    @BeforeEach
    void setUp() {
        repo = new InMemoryTransactionRepository();
        generator = new ReportGenerator(repo);
    }

    @Test
    void buildDataModel_sumsTotals() {
        List<Transaction> txns = List.of(
                TransactionFixtures.debit("100", "MerchantA", jan(5)),
                TransactionFixtures.credit("200", jan(6))
        );

        ReportDataModel model = generator.buildDataModel(txns, jan(1), jan(31));

        assertEquals(new BigDecimal("100"), model.totalDebit());
        assertEquals(new BigDecimal("200"), model.totalCredit());
        assertEquals(new BigDecimal("100"), model.netCashflow()); // 200 - 100
        assertEquals(2, model.transactionCount());
    }

    @Test
    void buildDataModel_groupsByMonth() {
        List<Transaction> txns = List.of(
                TransactionFixtures.debit("50", "MerchantA", jan(10)),
                TransactionFixtures.debit("75", "MerchantB", feb(15))
        );

        ReportDataModel model = generator.buildDataModel(txns, jan(1), feb(28));

        Map<String, BigDecimal[]> trend = model.monthlyTrend();
        assertTrue(trend.containsKey("2026-01"), "Should have 2026-01");
        assertTrue(trend.containsKey("2026-02"), "Should have 2026-02");
        assertEquals(new BigDecimal("50"), trend.get("2026-01")[0]);
        assertEquals(new BigDecimal("75"), trend.get("2026-02")[0]);
    }

    @Test
    void buildDataModel_aggregatesCategoryBreakdown() {
        Category food = TransactionFixtures.category("Food & Dining");
        Category travel = TransactionFixtures.category("Travel");

        List<Transaction> txns = List.of(
                TransactionFixtures.debitWithCategory("100", food, jan(5)),
                TransactionFixtures.debitWithCategory("50", food, jan(10)),
                TransactionFixtures.debitWithCategory("200", travel, jan(15))
        );

        ReportDataModel model = generator.buildDataModel(txns, jan(1), jan(31));

        Map<String, BigDecimal> breakdown = model.categoryBreakdown();
        assertTrue(breakdown.containsKey("Food & Dining"), "Should have Food & Dining");
        assertTrue(breakdown.containsKey("Travel"), "Should have Travel");
        assertEquals(new BigDecimal("150"), breakdown.get("Food & Dining"));
        assertEquals(new BigDecimal("200"), breakdown.get("Travel"));
    }

    @Test
    void buildDataModel_topMerchantsTop10ByAmountDesc() {
        List<Transaction> txns = new ArrayList<>();
        // Create 15 merchants with amounts 15, 14, 13, ..., 1
        for (int i = 15; i >= 1; i--) {
            txns.add(TransactionFixtures.debit(String.valueOf(i), "Merchant-" + i, jan(i % 28 + 1)));
        }

        ReportDataModel model = generator.buildDataModel(txns, jan(1), jan(31));

        List<Map.Entry<String, BigDecimal>> top = model.topMerchants();
        assertEquals(10, top.size(), "Should only return top 10 merchants");

        // Verify sorted descending
        for (int i = 0; i < top.size() - 1; i++) {
            assertTrue(top.get(i).getValue().compareTo(top.get(i + 1).getValue()) >= 0,
                    "Merchants should be sorted by amount descending");
        }

        // Top merchant should be Merchant-15 with amount 15
        assertEquals("Merchant-15", top.get(0).getKey());
        assertEquals(new BigDecimal("15"), top.get(0).getValue());
    }

    @Test
    void buildDataModel_tracksInvestments() {
        Category investments = TransactionFixtures.category("Investments");

        List<Transaction> txns = List.of(
                TransactionFixtures.debitWithCategory("5000", investments, jan(10))
        );

        ReportDataModel model = generator.buildDataModel(txns, jan(1), jan(31));

        Map<String, BigDecimal> investMonthly = model.investmentMonthly();
        assertTrue(investMonthly.containsKey("2026-01"), "Should have investment entry for 2026-01");
        assertEquals(new BigDecimal("5000"), investMonthly.get("2026-01"));
    }

    @Test
    void buildHtml_summaryHeaderIncludesAccountTypeBreakdown() throws IOException {
        List<Transaction> txns = List.of(
                TransactionFixtures.debit("300", "ShopA", jan(5)),
                TransactionFixtures.debitWithAccountType("150", "CardShop",
                        Transaction.AccountType.CREDIT_CARD, jan(6)),
                TransactionFixtures.credit("100", jan(10))
        );

        ReportDataModel model = generator.buildDataModel(txns, jan(1), jan(31));
        String html = generator.buildHtml(model);

        assertTrue(html.contains("account-type-row"),
                "Summary header should contain account-type-row section");
        assertTrue(html.contains("BANK"),
                "Account type breakdown should show BANK");
        assertTrue(html.contains("CREDIT"),
                "Account type breakdown should show CREDIT_CARD");
    }

    @Test
    void buildHtml_trendChartUsesGroupedBarWithCurrencyTooltip() throws IOException {
        List<Transaction> txns = List.of(
                TransactionFixtures.debit("500", "ShopA", jan(5)),
                TransactionFixtures.credit("200", jan(10)),
                TransactionFixtures.debit("300", "ShopB", feb(5))
        );

        ReportDataModel model = generator.buildDataModel(txns, jan(1), feb(28));
        String html = generator.buildHtml(model);

        // Trend chart should be a grouped bar chart
        assertTrue(html.contains("trend-chart"), "HTML should contain trend chart element");
        // Trend chart tooltip should use INR currency symbol
        assertTrue(html.contains("\\u20B9") || html.contains("\u20B9"),
                "Trend chart tooltip should format values as INR currency");
        // Trend chart should show both Debit and Credit series in legend
        assertTrue(html.contains("'Debit'") || html.contains("\"Debit\""),
                "Trend chart legend should include Debit");
        assertTrue(html.contains("'Credit'") || html.contains("\"Credit\""),
                "Trend chart legend should include Credit");
    }

    @Test
    void buildHtml_merchantChartIsHorizontalBarWithTopMerchants() throws IOException {
        List<Transaction> txns = List.of(
                TransactionFixtures.debit("500", "Supermart", jan(5)),
                TransactionFixtures.debit("300", "FuelStation", jan(10)),
                TransactionFixtures.debit("200", "BookShop", jan(15))
        );

        ReportDataModel model = generator.buildDataModel(txns, jan(1), jan(31));
        String html = generator.buildHtml(model);

        assertTrue(html.contains("merchant-chart"), "HTML should contain merchant-chart element");
        assertTrue(html.contains("topMerchants"), "HTML should reference topMerchants data");
        // Horizontal bar: xAxis is value-axis, yAxis is category-axis
        assertTrue(html.contains("xAxis:{type:'value'}") || html.contains("xAxis: {type: 'value'}"),
                "Merchant chart should use value xAxis (horizontal bar)");
        assertTrue(html.contains("yAxis:{type:'category'") || html.contains("yAxis: {type: 'category'"),
                "Merchant chart should use category yAxis (horizontal bar)");
        // Top merchant should appear in the JSON data
        assertTrue(html.contains("Supermart"), "Top merchant name should appear in report");
    }

    @Test
    void buildHtml_transactionTableHasSearchSortAndPagination() throws IOException {
        List<Transaction> txns = new ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            txns.add(TransactionFixtures.debit(String.valueOf(i * 10), "Merchant-" + i, jan(i % 28 + 1)));
        }

        ReportDataModel model = generator.buildDataModel(txns, jan(1), jan(31));
        String html = generator.buildHtml(model);

        assertTrue(html.contains("tx-search"), "Table should have a search input");
        assertTrue(html.contains("tx-prev"), "Table should have a prev pagination button");
        assertTrue(html.contains("tx-next"), "Table should have a next pagination button");
        assertTrue(html.contains("data-col"), "Column headers should carry data-col for sort");
        assertTrue(html.contains("cursor:pointer"), "Column headers should show pointer cursor");
        // PAGE=25 means with 30 rows the next button should be enabled on first render
        assertTrue(html.contains("PAGE=25") || html.contains("var PAGE=25"),
                "Page size should be 25");
    }

    @Test
    void buildHtml_categoryChartIsDonutWithSubcategoryDrilldown() throws IOException {
        Category food = TransactionFixtures.category("Food & Dining");
        Category travel = TransactionFixtures.category("Travel");

        List<Transaction> txns = List.of(
                TransactionFixtures.debitWithCategoryAndSubcategory("100", food, "Restaurants", jan(5)),
                TransactionFixtures.debitWithCategoryAndSubcategory("80", food, "Groceries", jan(10)),
                TransactionFixtures.debitWithCategory("200", travel, jan(15))
        );

        ReportDataModel model = generator.buildDataModel(txns, jan(1), jan(31));
        String html = generator.buildHtml(model);

        // Donut: pie with inner radius
        assertTrue(html.contains("category-donut-chart"), "HTML should contain category-donut-chart element");
        assertTrue(html.contains("'40%'") && html.contains("'70%'"),
                "Category chart should be a donut (inner + outer radius)");
        // Sub-chart for drill-down
        assertTrue(html.contains("category-sub-chart"), "HTML should contain category-sub-chart element");
        assertTrue(html.contains("categorySubBreakdown"), "HTML should reference categorySubBreakdown data");
        // Subcategory data should be in JSON
        assertTrue(html.contains("Restaurants"), "Subcategory 'Restaurants' should appear in report");
        assertTrue(html.contains("Groceries"), "Subcategory 'Groceries' should appear in report");
        // Click handler for drill-down
        assertTrue(html.contains("donut.on('click'") || html.contains("donut.on(\"click\""),
                "Donut chart should have a click handler for drill-down");
    }

    @Test
    void buildHtml_accountChartIsPieChartWithSpendSplit() throws IOException {
        List<Transaction> txns = List.of(
                TransactionFixtures.debit("300", "ShopA", jan(5)),
                TransactionFixtures.debitWithAccountType("150", "CardShop",
                        Transaction.AccountType.CREDIT_CARD, jan(6))
        );

        ReportDataModel model = generator.buildDataModel(txns, jan(1), jan(31));
        String html = generator.buildHtml(model);

        assertTrue(html.contains("account-chart"), "HTML should contain account-chart element");
        assertTrue(html.contains("type:'pie'"), "Account chart should be a pie chart");
        assertTrue(html.contains("Spend by Account Type"), "Pie chart should have correct title");
        // Debit-only data — credits should not affect pie slices
        assertTrue(html.contains("BANK") || html.contains("CREDIT"),
                "Pie data should reference account types");
    }

    @Test
    void buildHtml_investmentChartHasMonthlyBarAndCumulativeLine() throws IOException {
        Category investments = TransactionFixtures.category("Investments");

        List<Transaction> txns = List.of(
                TransactionFixtures.debitWithCategory("5000", investments, jan(10)),
                TransactionFixtures.debitWithCategory("3000", investments, feb(10))
        );

        ReportDataModel model = generator.buildDataModel(txns, jan(1), feb(28));
        String html = generator.buildHtml(model);

        assertTrue(html.contains("investment-chart"), "HTML should contain investment-chart element");
        assertTrue(html.contains("Investment Tracking"), "Investment chart should have correct title");
        // Combo chart: monthly bar series
        assertTrue(html.contains("name:'Monthly'") && html.contains("type:'bar'"),
                "Investment chart should have a Monthly bar series");
        // Combo chart: cumulative line series
        assertTrue(html.contains("name:'Cumulative'") && html.contains("type:'line'"),
                "Investment chart should have a Cumulative line series");
        // Dual y-axes for the combo
        assertTrue(html.contains("yAxisIndex:1"),
                "Cumulative line should use secondary y-axis");
    }

    @Test
    void generate_writesHtmlWithEchartsAndData(@TempDir Path tempDir) throws IOException {
        repo.add(
                TransactionFixtures.debit("100", "ShopA", jan(5)),
                TransactionFixtures.credit("50", jan(10))
        );

        Path outputPath = tempDir.resolve("report.html");
        Instant from = jan(1);
        Instant to = jan(31);

        generator.generate(from, to, outputPath);

        assertTrue(outputPath.toFile().exists(), "Output file should exist");
        String html = java.nio.file.Files.readString(outputPath);
        assertTrue(html.startsWith("<!DOCTYPE html>"), "HTML should start with DOCTYPE");
        assertTrue(html.contains("echarts"), "HTML should contain echarts");
        assertTrue(html.contains("REPORT_DATA"), "HTML should contain REPORT_DATA");
    }
}
