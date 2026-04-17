package org.example.core.repository;

import org.example.core.domain.SyncWatermark;

import java.util.Optional;
import java.util.UUID;

public interface SyncWatermarkRepository {
    Optional<SyncWatermark> findBySourceId(UUID sourceId);

    void save(SyncWatermark watermark);
}
