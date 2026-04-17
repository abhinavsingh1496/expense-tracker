package org.example.core.repository;

import org.example.core.domain.Category;
import org.example.core.domain.CategoryRule;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository {
    List<Category> findAll();

    void save(Category category);

    void saveRule(CategoryRule rule);

    Optional<Category> findByName(String name);
}
