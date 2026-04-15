package org.example.cli;

import org.example.core.repository.ConfigRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

class InMemoryConfigRepository implements ConfigRepository {

    private final Map<String, String> store = new HashMap<>();

    @Override
    public void set(String key, String value) {
        store.put(key, value);
    }

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(store.get(key));
    }
}
