package org.example.cli;

import org.example.core.domain.EmailSource;
import org.example.core.repository.EmailSourceRepository;

import java.util.List;

/** Placeholder until the storage module provides a real implementation. */
class UnsupportedEmailSourceRepository implements EmailSourceRepository {

    private static final UnsupportedEmailSourceRepository INSTANCE = new UnsupportedEmailSourceRepository();

    static UnsupportedEmailSourceRepository instance() { return INSTANCE; }
    private UnsupportedEmailSourceRepository() {}

    @Override public List<EmailSource> findAll() { throw new UnsupportedOperationException("storage module not wired"); }
    @Override public void save(EmailSource source) { throw new UnsupportedOperationException("storage module not wired"); }
}
