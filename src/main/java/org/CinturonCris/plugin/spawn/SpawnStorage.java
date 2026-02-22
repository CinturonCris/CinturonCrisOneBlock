package org.CinturonCris.plugin.spawn;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Stores spawn point (world, x, y, z, yaw, pitch) in spawn.json and tracks
 * which players have already had their first-join teleport in first_join_done.json.
 */
public final class SpawnStorage {

    private static final String SPAWN_FILE = "spawn.json";
    private static final String FIRST_JOIN_FILE = "first_join_done.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private SpawnStorage() {}

    /** Spawn point data. Null if not set. */
    public static final class SpawnData {
        public final String worldName;
        public final double x;
        public final double y;
        public final double z;
        public final float yaw;
        public final float pitch;

        public SpawnData(String worldName, double x, double y, double z, float yaw, float pitch) {
            this.worldName = worldName;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    public static SpawnData loadSpawn(Path dataDir) {
        if (dataDir == null) return null;
        Path path = dataDir.resolve(SPAWN_FILE);
        if (!Files.exists(path)) return null;
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root == null || !root.has("worldName")) return null;
            String worldName = root.get("worldName").getAsString();
            double x = root.has("x") ? root.get("x").getAsDouble() : 0;
            double y = root.has("y") ? root.get("y").getAsDouble() : 64;
            double z = root.has("z") ? root.get("z").getAsDouble() : 0;
            float yaw = root.has("yaw") ? root.get("yaw").getAsFloat() : 0f;
            float pitch = root.has("pitch") ? root.get("pitch").getAsFloat() : 0f;
            return new SpawnData(worldName, x, y, z, yaw, pitch);
        } catch (IOException e) {
            return null;
        }
    }

    public static void saveSpawn(Path dataDir, SpawnData data) {
        if (dataDir == null || data == null) return;
        try {
            Files.createDirectories(dataDir);
            Path path = dataDir.resolve(SPAWN_FILE);
            JsonObject root = new JsonObject();
            root.addProperty("worldName", data.worldName);
            root.addProperty("x", data.x);
            root.addProperty("y", data.y);
            root.addProperty("z", data.z);
            root.addProperty("yaw", data.yaw);
            root.addProperty("pitch", data.pitch);
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException ignored) {
        }
    }

    public static Set<UUID> loadFirstJoinDone(Path dataDir) {
        Set<UUID> set = new HashSet<>();
        if (dataDir == null) return set;
        Path path = dataDir.resolve(FIRST_JOIN_FILE);
        if (!Files.exists(path)) return set;
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root == null || !root.has("uuids")) return set;
            JsonArray arr = root.getAsJsonArray("uuids");
            for (int i = 0; i < arr.size(); i++) {
                try {
                    set.add(UUID.fromString(arr.get(i).getAsString()));
                } catch (Exception ignored) {
                }
            }
        } catch (IOException ignored) {
        }
        return set;
    }

    public static void saveFirstJoinDone(Path dataDir, Set<UUID> uuids) {
        if (dataDir == null || uuids == null) return;
        try {
            Files.createDirectories(dataDir);
            Path path = dataDir.resolve(FIRST_JOIN_FILE);
            JsonObject root = new JsonObject();
            JsonArray arr = new JsonArray();
            for (UUID uuid : uuids) {
                arr.add(uuid.toString());
            }
            root.add("uuids", arr);
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException ignored) {
        }
    }
}
