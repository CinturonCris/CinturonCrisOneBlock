package org.CinturonCris.plugin.spawn;

import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages spawn point and first-join tracking. Caches spawn from spawn.json
 * and first-join UUIDs from first_join_done.json.
 */
public final class SpawnManager {

    private final Path dataDir;
    private volatile SpawnStorage.SpawnData spawn;
    private final Set<UUID> firstJoinDone = ConcurrentHashMap.newKeySet();

    public SpawnManager(Path dataDir) {
        this.dataDir = dataDir;
        this.spawn = SpawnStorage.loadSpawn(dataDir);
        this.firstJoinDone.addAll(SpawnStorage.loadFirstJoinDone(dataDir));
    }

    public SpawnStorage.SpawnData getSpawn() {
        return spawn;
    }

    public void setSpawn(SpawnStorage.SpawnData data) {
        this.spawn = data;
        SpawnStorage.saveSpawn(dataDir, data);
    }

    public boolean hasFirstJoined(UUID playerUUID) {
        return playerUUID != null && firstJoinDone.contains(playerUUID);
    }

    public void markFirstJoined(UUID playerUUID) {
        if (playerUUID == null) return;
        firstJoinDone.add(playerUUID);
        SpawnStorage.saveFirstJoinDone(dataDir, firstJoinDone);
    }
}
