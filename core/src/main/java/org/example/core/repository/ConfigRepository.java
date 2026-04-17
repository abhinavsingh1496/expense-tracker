package org.example.core.repository;

import java.util.Optional;

public interface ConfigRepository {
    void set(String key, String value);

    Optional<String> get(String key);
}
