package com.eterocell.rhythhaus.session

/** Reads the playback session persisted by the legacy Preferences store. */
public interface PlaybackSessionLegacySnapshotSource {
    /**
     * Reads the legacy session, returning an empty snapshot when nothing was
     * ever persisted or the stored value cannot be decoded.
     */
    public suspend fun read(): PlaybackSessionSnapshot
}

/** Durable persistence seam for playback session snapshots and progress. */
public interface PlaybackSessionStore {
    /** Reads the last persisted playback session snapshot. */
    public suspend fun read(): PlaybackSessionSnapshot

    /** Persists a full structural playback session [snapshot]. */
    public suspend fun save(snapshot: PlaybackSessionSnapshot)

    /**
     * Persists only the playback position of the currently selected occurrence.
     *
     * The update is applied only while [currentOccurrenceId] is still the
     * persisted current occurrence; a stale occurrence is ignored so a
     * structural save that already moved on is never partially overwritten.
     * Negative positions are stored as zero.
     */
    public suspend fun savePosition(
        currentOccurrenceId: String,
        positionMillis: Long,
    )
}
