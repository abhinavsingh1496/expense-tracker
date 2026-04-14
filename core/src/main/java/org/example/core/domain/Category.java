package org.example.core.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class Category {

    private final UUID id;
    private final String name;
    private final boolean system;
    private final List<CategoryRule> rules;

    public Category(UUID id, String name, boolean system, List<CategoryRule> rules) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name is required");
        this.id = id != null ? id : UUID.randomUUID();
        this.name = name;
        this.system = system;
        this.rules = new ArrayList<>(rules != null ? rules : List.of());
    }

    public Category(String name, boolean system) {
        this(null, name, system, List.of());
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public boolean isSystem() { return system; }

    public List<CategoryRule> getRules() {
        return Collections.unmodifiableList(rules);
    }

    /** Derived from distinct subCategory values across all rules. */
    public List<String> getSubCategories() {
        return rules.stream()
                .map(CategoryRule::getSubCategory)
                .filter(s -> s != null && !s.isBlank())
                .distinct()
                .collect(Collectors.toList());
    }

    public void addRule(CategoryRule rule) {
        rules.add(rule);
    }
}
