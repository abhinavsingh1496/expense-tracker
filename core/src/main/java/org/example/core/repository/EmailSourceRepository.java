package org.example.core.repository;

import org.example.core.domain.EmailSource;

import java.util.List;

public interface EmailSourceRepository {
    List<EmailSource> findAll();
    void save(EmailSource source);
}
