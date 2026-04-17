package org.example.core.repository;

import org.example.core.domain.EmailSource;

import java.util.List;
import java.util.Optional;

public interface EmailSourceRepository {
    List<EmailSource> findAll();

    void save(EmailSource source);

    Optional<EmailSource> findByEmail(String emailAddress);
}
