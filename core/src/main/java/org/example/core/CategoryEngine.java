package org.example.core;

import org.example.core.domain.Category;
import org.example.core.domain.CategoryRule;
import org.example.core.domain.Transaction;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Evaluates categorization rules against a transaction.
 * Evaluation order: SENDER → MERCHANT → KEYWORD.
 * Within each type, the rule with the lowest priority number wins.
 */
public class CategoryEngine {

    private final List<Category> categories;

    public CategoryEngine(List<Category> categories) {
        this.categories = List.copyOf(categories);
    }

    public Optional<Category> categorize(Transaction transaction) {
        for (CategoryRule.MatchType matchType : CategoryRule.MatchType.values()) {
            Optional<Category> match = findMatch(transaction, matchType);
            if (match.isPresent()) {
                return match;
            }
        }
        return Optional.empty();
    }

    private Optional<Category> findMatch(Transaction transaction, CategoryRule.MatchType matchType) {
        record CandidateRule(Category category, CategoryRule rule) {
        }

        return categories.stream()
                .flatMap(cat -> cat.getRules().stream()
                        .filter(r -> r.getMatchType() == matchType)
                        .filter(r -> matches(r, transaction))
                        .map(r -> new CandidateRule(cat, r)))
                .min(Comparator.comparingInt(cr -> cr.rule().getPriority()))
                .map(CandidateRule::category);
    }

    private boolean matches(CategoryRule rule, Transaction transaction) {
        String pattern = rule.getPattern().toLowerCase();
        return switch (rule.getMatchType()) {
            case SENDER -> {
                String sender = transaction.getEmailSource().getEmailAddress();
                yield sender != null && sender.toLowerCase().contains(pattern);
            }
            case MERCHANT -> {
                String merchant = transaction.getMerchant();
                yield merchant != null && merchant.toLowerCase().contains(pattern);
            }
            case KEYWORD -> {
                String description = transaction.getDescription();
                String subject = transaction.getRawEmailSubject();
                String merchant = transaction.getMerchant();
                yield (description != null && description.toLowerCase().contains(pattern))
                        || (subject != null && subject.toLowerCase().contains(pattern))
                        || (merchant != null && merchant.toLowerCase().contains(pattern));
            }
        };
    }
}
