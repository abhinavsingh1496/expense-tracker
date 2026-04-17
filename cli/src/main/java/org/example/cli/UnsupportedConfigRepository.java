package org.example.cli;

import org.example.core.repository.ConfigRepository;

import java.util.Optional;

/**
 * Placeholder until the storage module provides a real implementation.
 */
class UnsupportedConfigRepository implements ConfigRepository {

    private static final UnsupportedConfigRepository INSTANCE = new UnsupportedConfigRepository();

    private UnsupportedConfigRepository() {
    }

    static UnsupportedConfigRepository instance() {
        return INSTANCE;
    }

    @Override
    public void set(String key, String value) {
        throw new UnsupportedOperationException("storage module not wired");
    }

    @Override
    public Optional<String> get(String key) {
        throw new UnsupportedOperationException("storage module not wired");
    }
}
