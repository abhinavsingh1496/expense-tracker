package org.example.reporting;

import org.example.core.domain.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Immutable snapshot of all data needed to render the HTML expense report.
 * monthlyTrend values: BigDecimal[0] = debit, BigDecimal[1] = credit for that "yyyy-MM" key.
 * byAccountType values: BigDecimal[0] = debit, BigDecimal[1] = credit.
 * categorySubBreakdown: category name -> (subcategory name -> total debit).
 */
public record ReportDataModel(
        Instant from,
        Instant to,
        BigDecimal totalDebit,
        BigDecimal totalCredit,
        BigDecimal netCashflow,
        int transactionCount,
        Map<Transaction.AccountType, BigDecimal[]> byAccountType,
        Map<String, BigDecimal[]> monthlyTrend,       // key: "yyyy-MM"
        Map<String, BigDecimal> categoryBreakdown,    // category name -> total debit
        List<Map.Entry<String, BigDecimal>> topMerchants,  // top 10, sorted by amount desc
        Map<String, BigDecimal> investmentMonthly,    // "yyyy-MM" -> total from Investments category
        List<Transaction> transactions,
        Map<String, Map<String, BigDecimal>> categorySubBreakdown  // category -> subcategory -> total debit
) {
}
