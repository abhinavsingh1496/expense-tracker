package org.example.cli;

import org.example.core.domain.SyncWatermark;
import org.example.core.repository.SyncWatermarkRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

class InMemorySyncWatermarkRepository implements SyncWatermarkRepository {

    private final Map<UUID, SyncWatermark> store = new HashMap<>();

    @Override
    public Optional<SyncWatermark> findBySourceId(UUID sourceId) {
        return Optional.ofNullable(store.get(sourceId));
    }

    @Override
    public void save(SyncWatermark watermark) {
        store.put(watermark.getSourceId(), watermark);
    }
}
