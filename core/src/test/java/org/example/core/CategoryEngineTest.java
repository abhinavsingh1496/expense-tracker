package org.example.core;

import org.example.core.domain.Category;
import org.example.core.domain.CategoryRule;
import org.example.core.domain.EmailSource;
import org.example.core.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryEngineTest {

    private static final EmailSource EMAIL_SOURCE = new EmailSource(
            UUID.randomUUID(), EmailSource.Provider.GMAIL, "alerts@hdfcbank.net", "HDFC", "{}");

    @Test
    void categorize_matchesSenderRule() {
        Category banking = category("Banking");
        banking.addRule(new CategoryRule(CategoryRule.MatchType.SENDER, "alerts@hdfcbank.net", null, 0));

        CategoryEngine engine = new CategoryEngine(List.of(banking));
        Optional<Category> result = engine.categorize(transaction("Zomato", null));

        assertEquals("Banking", result.map(Category::getName).orElse(null));
    }

    @Test
    void categorize_matchesMerchantRule() {
        Category food = category("Food & Dining");
        food.addRule(new CategoryRule(CategoryRule.MatchType.MERCHANT, "Swiggy", null, 0));

        CategoryEngine engine = new CategoryEngine(List.of(food));
        Optional<Category> result = engine.categorize(transaction("Swiggy", null));

        assertEquals("Food & Dining", result.map(Category::getName).orElse(null));
    }

    @Test
    void categorize_matchesKeywordRuleInDescription() {
        Category travel = category("Travel");
        travel.addRule(new CategoryRule(CategoryRule.MatchType.KEYWORD, "flight", null, 0));

        CategoryEngine engine = new CategoryEngine(List.of(travel));
        Optional<Category> result = engine.categorize(transactionWithDescription("Swiggy", "flight booking confirmed"));

        assertEquals("Travel", result.map(Category::getName).orElse(null));
    }

    @Test
    void categorize_senderRuleBeatenByHigherPriorityMerchantOfSameType() {
        Category food = category("Food & Dining");
        food.addRule(new CategoryRule(CategoryRule.MatchType.MERCHANT, "Swiggy", null, 0));

        Category food2 = category("Groceries");
        food2.addRule(new CategoryRule(CategoryRule.MatchType.MERCHANT, "Swiggy", null, 1));

        CategoryEngine engine = new CategoryEngine(List.of(food, food2));
        Optional<Category> result = engine.categorize(transaction("Swiggy", null));

        assertEquals("Food & Dining", result.map(Category::getName).orElse(null),
                "lower priority number (0) wins over higher (1)");
    }

    @Test
    void categorize_senderTakesPrecedenceOverMerchant() {
        Category banking = category("Banking");
        banking.addRule(new CategoryRule(CategoryRule.MatchType.SENDER, "alerts@hdfcbank.net", null, 0));

        Category food = category("Food & Dining");
        food.addRule(new CategoryRule(CategoryRule.MatchType.MERCHANT, "Swiggy", null, 0));

        // Transaction from HDFC alert, merchant is Swiggy
        CategoryEngine engine = new CategoryEngine(List.of(food, banking));
        Optional<Category> result = engine.categorize(transaction("Swiggy", null));

        assertEquals("Banking", result.map(Category::getName).orElse(null),
                "SENDER rule should take precedence over MERCHANT rule");
    }

    @Test
    void categorize_noMatchReturnsEmpty() {
        Category food = category("Food & Dining");
        food.addRule(new CategoryRule(CategoryRule.MatchType.MERCHANT, "Swiggy", null, 0));

        CategoryEngine engine = new CategoryEngine(List.of(food));
        Optional<Category> result = engine.categorize(transaction("Amazon", null));

        assertTrue(result.isEmpty(), "no rule match should return empty");
    }

    @Test
    void categorize_merchantMatchIsCaseInsensitive() {
        Category shopping = category("Shopping");
        shopping.addRule(new CategoryRule(CategoryRule.MatchType.MERCHANT, "amazon", null, 0));

        CategoryEngine engine = new CategoryEngine(List.of(shopping));
        Optional<Category> result = engine.categorize(transaction("AMAZON", null));

        assertEquals("Shopping", result.map(Category::getName).orElse(null));
    }

    // ---- helpers ----

    private Category category(String name) {
        return new Category(UUID.randomUUID(), name, false, null);
    }

    private Transaction transaction(String merchant, String description) {
        return Transaction.builder()
                .messageId("msg-" + UUID.randomUUID())
                .emailSource(EMAIL_SOURCE)
                .amount(new BigDecimal("100.00"))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant(merchant)
                .description(description)
                .transactedAt(Instant.now())
                .build();
    }

    private Transaction transactionWithDescription(String merchant, String description) {
        return transaction(merchant, description);
    }
}
