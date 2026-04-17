package org.example.cli;

import org.example.core.domain.Category;
import org.example.core.domain.CategoryRule;
import org.example.core.domain.EmailSource;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigCommandTest {

    // ---- list-sources ----

    @Test
    void listSources_printsHeaderAndOneRow() {
        InMemoryEmailSourceRepository srcRepo = new InMemoryEmailSourceRepository();
        EmailSource src = new EmailSource(UUID.randomUUID(), EmailSource.Provider.GMAIL,
                "alice@gmail.com", "Alice", "{}");
        srcRepo.add(src);

        ConfigCommand.ListSourcesCommand cmd = new ConfigCommand.ListSourcesCommand(srcRepo);

        String output = captureOut(() -> cmd.call());

        assertTrue(output.contains("alice@gmail.com"), "should print email");
        assertTrue(output.contains("GMAIL"), "should print provider");
        assertTrue(output.contains("Alice"), "should print display name");
    }

    @Test
    void listSources_emptyPrintsNoSources() {
        InMemoryEmailSourceRepository srcRepo = new InMemoryEmailSourceRepository();
        ConfigCommand.ListSourcesCommand cmd = new ConfigCommand.ListSourcesCommand(srcRepo);

        String output = captureOut(() -> cmd.call());

        assertTrue(output.contains("No sources"), "should print no-sources message");
    }

    // ---- list-rules ----

    @Test
    void listRules_printsRulesForAllCategories() {
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();
        Category food = TransactionFixtures.category("Food & Dining");
        food.addRule(new CategoryRule(CategoryRule.MatchType.MERCHANT, "Swiggy", "Delivery", 1));
        catRepo.add(food);

        ConfigCommand.ListRulesCommand cmd = new ConfigCommand.ListRulesCommand(catRepo);

        String output = captureOut(() -> cmd.call());

        assertTrue(output.contains("Food & Dining"), "should print category name");
        assertTrue(output.contains("Swiggy"), "should print rule pattern");
        assertTrue(output.contains("MERCHANT"), "should print match type");
    }

    @Test
    void listRules_emptyPrintsNoRules() {
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();
        ConfigCommand.ListRulesCommand cmd = new ConfigCommand.ListRulesCommand(catRepo);

        String output = captureOut(() -> cmd.call());

        assertTrue(output.contains("No rules"), "should print no-rules message");
    }

    // ---- set ----

    @Test
    void set_storesKeyValue() {
        InMemoryConfigRepository configRepo = new InMemoryConfigRepository();
        ConfigCommand.SetCommand cmd = new ConfigCommand.SetCommand(configRepo);
        cmd.setKey("app.timezone");
        cmd.setValue("Asia/Kolkata");

        int exitCode = cmd.call();

        assertEquals(0, exitCode);
        assertEquals("Asia/Kolkata", configRepo.get("app.timezone").orElse(null));
    }

    @Test
    void set_printConfirmation() {
        InMemoryConfigRepository configRepo = new InMemoryConfigRepository();
        ConfigCommand.SetCommand cmd = new ConfigCommand.SetCommand(configRepo);
        cmd.setKey("app.timezone");
        cmd.setValue("UTC");

        String output = captureOut(() -> cmd.call());

        assertTrue(output.contains("app.timezone"), "confirmation should mention key");
        assertTrue(output.contains("UTC"), "confirmation should mention value");
    }

    // ---- add-rule ----

    @Test
    void addRule_savesRuleToExistingCategory() {
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();
        catRepo.add(TransactionFixtures.category("Food & Dining"));

        ConfigCommand.AddRuleCommand cmd = new ConfigCommand.AddRuleCommand(catRepo);
        cmd.setCategoryName("Food & Dining");
        cmd.setMatchType(CategoryRule.MatchType.MERCHANT);
        cmd.setPattern("Swiggy");

        int exitCode = cmd.call();

        assertEquals(0, exitCode);
        Category cat = catRepo.findByName("Food & Dining").orElseThrow();
        assertEquals(1, cat.getRules().size());
        assertEquals("Swiggy", cat.getRules().get(0).getPattern());
    }

    @Test
    void addRule_createsNewCategoryWhenMissing() {
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        ConfigCommand.AddRuleCommand cmd = new ConfigCommand.AddRuleCommand(catRepo);
        cmd.setCategoryName("Shopping");
        cmd.setMatchType(CategoryRule.MatchType.SENDER);
        cmd.setPattern("alerts@amazon.in");

        cmd.call();

        assertTrue(catRepo.findByName("Shopping").isPresent());
        assertEquals(1, catRepo.findByName("Shopping").get().getRules().size());
    }

    @Test
    void addRule_printsConfirmation() {
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        ConfigCommand.AddRuleCommand cmd = new ConfigCommand.AddRuleCommand(catRepo);
        cmd.setCategoryName("Travel");
        cmd.setMatchType(CategoryRule.MatchType.KEYWORD);
        cmd.setPattern("flight");

        String output = captureOut(() -> cmd.call());

        assertTrue(output.contains("Travel"), "confirmation should mention category");
        assertTrue(output.contains("flight"), "confirmation should mention pattern");
    }

    // ---- helpers ----

    private String captureOut(Runnable action) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(baos));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        return baos.toString();
    }
}
