package org.example.storage;

import org.example.core.domain.Category;
import org.example.core.domain.CategoryRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class MySqlCategoryRepositoryTest {

    private static DataSource ds;
    private MySqlCategoryRepository repo;

    @BeforeAll
    static void setUpSchema() throws Exception {
        ds = H2TestSupport.createDataSource("cattest");
        H2TestSupport.createSchema(ds);
    }

    @BeforeEach
    void setUp() throws Exception {
        H2TestSupport.clearTables(ds);
        repo = new MySqlCategoryRepository(ds);
    }

    @Test
    void findAll_returnsEmpty_whenNoCategories() {
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void save_andFindAll_roundTrips() {
        repo.save(new Category("Food", false));

        List<Category> all = repo.findAll();

        assertEquals(1, all.size());
        assertEquals("Food", all.get(0).getName());
        assertFalse(all.get(0).isSystem());
    }

    @Test
    void save_systemCategory_persistsFlag() {
        repo.save(new Category("Uncategorised", true));

        List<Category> all = repo.findAll();
        assertTrue(all.get(0).isSystem());
    }

    @Test
    void findByName_returnsCategory_whenExists() {
        repo.save(new Category("Travel", false));

        Optional<Category> found = repo.findByName("Travel");

        assertTrue(found.isPresent());
        assertEquals("Travel", found.get().getName());
    }

    @Test
    void findByName_returnsEmpty_whenNotExists() {
        assertTrue(repo.findByName("Unknown").isEmpty());
    }

    @Test
    void saveRule_doesNotThrow() {
        // saveRule is a no-op in SQL; rules are persisted via save(Category).
        // This matches InMemory behaviour and the interface contract.
        CategoryRule rule = new CategoryRule(
                CategoryRule.MatchType.MERCHANT, "Zomato", "Delivery", 10);
        assertDoesNotThrow(() -> repo.saveRule(rule));
    }

    @Test
    void save_persistsRulesAlreadyAddedToCategory() {
        Category food = new Category("Food", false);
        CategoryRule rule = new CategoryRule(
                CategoryRule.MatchType.MERCHANT, "Swiggy", "Delivery", 5);
        food.addRule(rule);
        repo.save(food);

        List<Category> all = repo.findAll();
        Category loaded = all.get(0);
        assertEquals(1, loaded.getRules().size());
        assertEquals("Swiggy", loaded.getRules().get(0).getPattern());
        assertEquals("Delivery", loaded.getRules().get(0).getSubCategory());
    }
}
