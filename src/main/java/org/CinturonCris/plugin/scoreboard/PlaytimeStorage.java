package org.CinturonCris.plugin.scoreboard;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlaytimeStorage {
    
    private PlaytimeEntry[] entries;
    
    public PlaytimeStorage() {
        this.entries = new PlaytimeEntry[0];
    }
    
    public PlaytimeStorage(PlaytimeEntry[] entries) {
        this.entries = entries != null ? entries : new PlaytimeEntry[0];
    }
    
    public void setEntries(PlaytimeEntry[] entries) {
        this.entries = entries != null ? entries : new PlaytimeEntry[0];
    }
    
    public long getPlaytime(UUID playerUUID) {
        if (playerUUID == null) {
            return 0L;
        }
        for (PlaytimeEntry entry : entries) {
            if (entry != null && entry.playerUUID != null && entry.playerUUID.equals(playerUUID)) {
                return entry.playtimeMs;
            }
        }
        return 0L;
    }
    
    public void setPlaytime(UUID playerUUID, long playtimeMs) {
        if (playerUUID == null) {
            return;
        }
        // Buscar si ya existe
        for (int i = 0; i < entries.length; i++) {
            if (entries[i] != null && entries[i].playerUUID != null && entries[i].playerUUID.equals(playerUUID)) {
                entries[i].playtimeMs = playtimeMs;
                return;
            }
        }
        // Si no existe, agregar nuevo entry
        PlaytimeEntry[] newEntries = new PlaytimeEntry[entries.length + 1];
        System.arraycopy(entries, 0, newEntries, 0, entries.length);
        newEntries[entries.length] = new PlaytimeEntry(playerUUID, playtimeMs);
        this.entries = newEntries;
    }
    
    public Map<UUID, Long> toMap() {
        Map<UUID, Long> map = new HashMap<>();
        for (PlaytimeEntry entry : entries) {
            if (entry != null && entry.playerUUID != null) {
                map.put(entry.playerUUID, entry.playtimeMs);
            }
        }
        return map;
    }
    
    public static PlaytimeStorage fromMap(Map<UUID, Long> map) {
        if (map == null || map.isEmpty()) {
            return new PlaytimeStorage();
        }
        PlaytimeEntry[] entries = new PlaytimeEntry[map.size()];
        int i = 0;
        for (Map.Entry<UUID, Long> entry : map.entrySet()) {
            entries[i++] = new PlaytimeEntry(entry.getKey(), entry.getValue());
        }
        return new PlaytimeStorage(entries);
    }
    
    public PlaytimeEntry[] getEntries() {
        return entries;
    }
    
    public static final class PlaytimeEntry {
        public UUID playerUUID;
        public long playtimeMs;
        
        public PlaytimeEntry() {
            this.playerUUID = null;
            this.playtimeMs = 0L;
        }
        
        public PlaytimeEntry(UUID playerUUID, long playtimeMs) {
            this.playerUUID = playerUUID;
            this.playtimeMs = playtimeMs;
        }
        
        public static final BuilderCodec<PlaytimeEntry> CODEC = BuilderCodec
            .builder(PlaytimeEntry.class, PlaytimeEntry::new)
            .append(
                new KeyedCodec<>("PlayerUUID", Codec.STRING),
                (entry, uuidStr) -> {
                    try {
                        entry.playerUUID = UUID.fromString(uuidStr);
                    } catch (IllegalArgumentException ignored) {
                        entry.playerUUID = null;
                    }
                },
                (entry) -> entry.playerUUID != null ? entry.playerUUID.toString() : ""
            ).add()
            .append(
                new KeyedCodec<>("PlaytimeMs", Codec.LONG),
                (entry, ms) -> entry.playtimeMs = ms,
                (entry) -> entry.playtimeMs
            ).add()
            .build();
    }
    
    public static final ArrayCodec<PlaytimeEntry> ENTRY_ARRAY_CODEC = new ArrayCodec<>(PlaytimeEntry.CODEC, PlaytimeEntry[]::new);
    
    public static final BuilderCodec<PlaytimeStorage> CODEC = BuilderCodec
        .builder(PlaytimeStorage.class, PlaytimeStorage::new)
        .append(
            new KeyedCodec<>("Entries", ENTRY_ARRAY_CODEC),
            (storage, entries) -> {
                storage.setEntries(entries);
            },
            (storage) -> storage.entries
        ).add()
        .build();
}
