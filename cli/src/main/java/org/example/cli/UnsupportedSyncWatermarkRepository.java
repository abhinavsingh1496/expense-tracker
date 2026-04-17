package org.example.cli;

import org.example.core.domain.SyncWatermark;
import org.example.core.repository.SyncWatermarkRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Placeholder until the storage module provides a real implementation.
 */
class UnsupportedSyncWatermarkRepository implements SyncWatermarkRepository {

    private static final UnsupportedSyncWatermarkRepository INSTANCE =
            new UnsupportedSyncWatermarkRepository();

    private UnsupportedSyncWatermarkRepository() {
    }

    static UnsupportedSyncWatermarkRepository instance() {
        return INSTANCE;
    }

    @Override
    public Optional<SyncWatermark> findBySourceId(UUID sourceId) {
        throw new UnsupportedOperationException("storage module not wired");
    }

    @Override
    public void save(SyncWatermark watermark) {
        throw new UnsupportedOperationException("storage module not wired");
    }
}
