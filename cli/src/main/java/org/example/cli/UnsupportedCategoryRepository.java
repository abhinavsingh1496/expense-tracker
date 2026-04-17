package org.example.cli;

import org.example.core.domain.Category;
import org.example.core.domain.CategoryRule;
import org.example.core.repository.CategoryRepository;

import java.util.List;
import java.util.Optional;

/**
 * Placeholder until the storage module provides a real implementation.
 */
class UnsupportedCategoryRepository implements CategoryRepository {

    private static final UnsupportedCategoryRepository INSTANCE = new UnsupportedCategoryRepository();

    private UnsupportedCategoryRepository() {
    }

    static UnsupportedCategoryRepository instance() {
        return INSTANCE;
    }

    @Override
    public List<Category> findAll() {
        throw new UnsupportedOperationException("storage module not wired");
    }

    @Override
    public void save(Category category) {
        throw new UnsupportedOperationException("storage module not wired");
    }

    @Override
    public void saveRule(CategoryRule rule) {
        throw new UnsupportedOperationException("storage module not wired");
    }

    @Override
    public Optional<Category> findByName(String name) {
        throw new UnsupportedOperationException("storage module not wired");
    }
}
