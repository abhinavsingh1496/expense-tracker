package org.example.core.domain;

import java.util.UUID;

public class CategoryRule {

    private final UUID id;
    private final MatchType matchType;
    private final String pattern;
    private final String subCategory;
    private final int priority;
    public CategoryRule(UUID id, MatchType matchType, String pattern, String subCategory, int priority) {
        if (matchType == null) throw new IllegalArgumentException("matchType is required");
        if (pattern == null || pattern.isBlank()) throw new IllegalArgumentException("pattern is required");
        this.id = id != null ? id : UUID.randomUUID();
        this.matchType = matchType;
        this.pattern = pattern;
        this.subCategory = subCategory;
        this.priority = priority;
    }

    public CategoryRule(MatchType matchType, String pattern, String subCategory, int priority) {
        this(null, matchType, pattern, subCategory, priority);
    }

    public UUID getId() {
        return id;
    }

    public MatchType getMatchType() {
        return matchType;
    }

    public String getPattern() {
        return pattern;
    }

    public String getSubCategory() {
        return subCategory;
    }

    public int getPriority() {
        return priority;
    }

    public enum MatchType {SENDER, MERCHANT, KEYWORD}
}
