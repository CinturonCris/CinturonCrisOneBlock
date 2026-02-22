package org.CinturonCris.plugin.oneblock;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Persists oneblock island data: player UUID -> base position and break count.
 */
public class OneblockStorage {

    public static final BuilderCodec<OneblockStorage> CODEC =
            BuilderCodec.<OneblockStorage>builder(
                            OneblockStorage.class,
                            OneblockStorage::new
                    )
                    .append(
                            new KeyedCodec<>("Entries",
                                    new ArrayCodec<>(IslandEntry.CODEC, IslandEntry[]::new)
                            ),
                            (s, entries, extra) -> s.setEntries(entries),
                            (s, extra) -> s.getEntries()
                    )
                    .add()
                    .append(
                            new KeyedCodec<>("NextIslandIndex", Codec.INTEGER),
                            (s, v, extra) -> s.nextIslandIndex = v != null ? v : 0,
                            (s, extra) -> s.nextIslandIndex
                    )
                    .add()
                    .build();

    private Map<UUID, IslandEntry> islands = new HashMap<>();
    private int nextIslandIndex = 0;

    public OneblockStorage() {}

    public IslandEntry[] getEntries() {
        if (islands == null || islands.isEmpty()) {
            return new IslandEntry[0];
        }
        IslandEntry[] arr = new IslandEntry[islands.size()];
        int i = 0;
        for (Map.Entry<UUID, IslandEntry> e : islands.entrySet()) {
            IslandEntry entry = e.getValue();
            if (entry != null) {
                entry.playerUUID = e.getKey();
                arr[i++] = entry;
            }
        }
        return i == arr.length ? arr : java.util.Arrays.copyOf(arr, i);
    }

    public void setEntries(IslandEntry[] entries) {
        this.islands = new HashMap<>();
        if (entries != null) {
            for (IslandEntry e : entries) {
                if (e != null && e.playerUUID != null) {
                    this.islands.put(e.playerUUID, e);
                }
            }
        }
    }

    public Map<UUID, IslandEntry> getIslands() {
        return islands;
    }

    public void setIslands(Map<UUID, IslandEntry> islands) {
        this.islands = islands != null ? islands : new HashMap<>();
    }

    public int getNextIslandIndex() {
        return nextIslandIndex;
    }

    public void setNextIslandIndex(int nextIslandIndex) {
        this.nextIslandIndex = nextIslandIndex;
    }

    public static class IslandEntry {
        public static final BuilderCodec<IslandEntry> CODEC =
                BuilderCodec.<IslandEntry>builder(
                                IslandEntry.class,
                                IslandEntry::new
                        )
                        .append(
                                new KeyedCodec<>("PlayerUUID", Codec.STRING),
                                (e, s, extra) -> e.playerUUID = s != null && !s.isEmpty() ? UUID.fromString(s) : null,
                                (e, extra) -> e.playerUUID != null ? e.playerUUID.toString() : ""
                        )
                        .add()
                        .append(
                                new KeyedCodec<>("BaseX", Codec.INTEGER),
                                (e, v, extra) -> e.baseX = v != null ? v : 0,
                                (e, extra) -> e.baseX
                        )
                        .add()
                        .append(
                                new KeyedCodec<>("BaseZ", Codec.INTEGER),
                                (e, v, extra) -> e.baseZ = v != null ? v : 0,
                                (e, extra) -> e.baseZ
                        )
                        .add()
                        .append(
                                new KeyedCodec<>("BreakCount", Codec.INTEGER),
                                (e, v, extra) -> e.breakCount = v != null ? v : 0,
                                (e, extra) -> e.breakCount
                        )
                        .add()
                        .append(
                                new KeyedCodec<>("InitialBlockPlaced", Codec.BOOLEAN),
                                (e, v, extra) -> e.initialBlockPlaced = Boolean.TRUE.equals(v),
                                (e, extra) -> e.initialBlockPlaced
                        )
                        .add()
                        .build();

        public UUID playerUUID;
        public int baseX;
        public int baseZ;
        public int breakCount;
        /** True after the oneblock has been placed the first time (on first /is or /ob). Never place again on teleport. */
        public boolean initialBlockPlaced;

        public IslandEntry() {
            this.playerUUID = null;
            this.baseX = 0;
            this.baseZ = 0;
            this.breakCount = 0;
            this.initialBlockPlaced = false;
        }

        public IslandEntry(UUID playerUUID, int baseX, int baseZ, int breakCount) {
            this.playerUUID = playerUUID;
            this.baseX = baseX;
            this.baseZ = baseZ;
            this.breakCount = breakCount;
            this.initialBlockPlaced = false;
        }
    }
}
