package org.example.cli;

import org.example.core.domain.Category;
import org.example.core.domain.CategoryRule;
import org.example.core.repository.CategoryRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

class InMemoryCategoryRepository implements CategoryRepository {

    private final List<Category> categories = new ArrayList<>();

    void add(Category... cats) {
        categories.addAll(Arrays.asList(cats));
    }

    @Override
    public List<Category> findAll() {
        return new ArrayList<>(categories);
    }

    @Override
    public void save(Category category) {
        categories.add(category);
    }

    @Override
    public void saveRule(CategoryRule rule) {
        // no-op for tests
    }

    @Override
    public Optional<Category> findByName(String name) {
        return categories.stream().filter(c -> c.getName().equals(name)).findFirst();
    }
}
