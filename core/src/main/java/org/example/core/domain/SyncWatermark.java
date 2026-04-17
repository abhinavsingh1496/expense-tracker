package org.example.core.domain;

import java.time.Instant;
import java.util.UUID;

public class SyncWatermark {

    private final UUID id;
    private final UUID sourceId;
    private Instant lastSyncedAt;

    public SyncWatermark(UUID id, UUID sourceId, Instant lastSyncedAt) {
        if (sourceId == null) throw new IllegalArgumentException("sourceId is required");
        if (lastSyncedAt == null) throw new IllegalArgumentException("lastSyncedAt is required");
        this.id = id != null ? id : UUID.randomUUID();
        this.sourceId = sourceId;
        this.lastSyncedAt = lastSyncedAt;
    }

    public SyncWatermark(UUID sourceId, Instant lastSyncedAt) {
        this(null, sourceId, lastSyncedAt);
    }

    public UUID getId() {
        return id;
    }

    public UUID getSourceId() {
        return sourceId;
    }

    public Instant getLastSyncedAt() {
        return lastSyncedAt;
    }

    public void setLastSyncedAt(Instant lastSyncedAt) {
        if (lastSyncedAt == null) throw new IllegalArgumentException("lastSyncedAt is required");
        this.lastSyncedAt = lastSyncedAt;
    }
}
