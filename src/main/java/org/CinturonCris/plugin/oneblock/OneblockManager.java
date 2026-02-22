package org.CinturonCris.plugin.oneblock;

import org.CinturonCris.plugin.config.PluginConfig;
import org.CinturonCris.plugin.util.FileUtils;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.console.ConsoleSender;
import com.hypixel.hytale.server.core.util.BsonUtil;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

/**
 * Manages oneblock islands: positions, break count, and block regeneration.
 * Island area per player: 150 blocks apart. Oneblock at (baseX, OB_Y, baseZ).
 * Max expandable platform: 100x100 around center.
 */
public class OneblockManager {

    private static OneblockManager INSTANCE;

    /** World name for all oneblock islands (e.g. created with: worlds add CrisOneblock --gen=Void). */
    public static final String ONEBLOCK_WORLD_NAME = "CrisOneblock";

    public static final int ISLAND_SPACING = 150;
    public static final int OB_Y = 64;
    public static final int MAX_EXPAND_SIZE = 100;

    /** Default block progression if oneblock_blocks.yml is missing or empty. */
    private static final String[] DEFAULT_BLOCK_PROGRESSION = new String[]{
            "Rock_Stone", "Rock_Stone", "Rock_Cobble", "Rock_Cobble", "Ore_Coal", "Rock_Stone",
            "Ore_Iron", "Rock_Stone", "Rock_Stone", "Ore_Coal", "Rock_Cobble", "Ore_Gold",
            "Rock_Stone", "Dirt", "Dirt", "Grass_Block", "Rock_Stone", "Ore_Coal", "Ore_Iron",
            "Rock_Cobble", "Rock_Stone", "Ore_Gold", "Rock_Stone", "Dirt", "Grass_Block",
            "Rock_Stone", "Ore_Coal", "Rock_Stone", "Ore_Iron", "Rock_Stone"
    };

    /** Loaded from oneblock_blocks.yml: phases with objective and blocks. */
    private volatile List<OneblockPhaseConfig> phases = new ArrayList<>();
    /** Cumulative block count at start of each phase: [0, obj0, obj0+obj1, ...]. */
    private volatile int[] phaseStartBreakCount = new int[0];

    private OneblockStorage storage = new OneblockStorage();
    private final ConcurrentHashMap<UUID, OneblockStorage.IslandEntry> cache = new ConcurrentHashMap<>();
    private boolean dirty = false;
    private final HytaleLogger logger = HytaleLogger.getLogger().getSubLogger("Oneblock");
    private Thread saveThread;

    public static synchronized OneblockManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new OneblockManager();
        }
        return INSTANCE;
    }

    /** Returns the oneblock world (CrisOneblock), or null if not loaded. */
    public static World getOneblockWorld() {
        Universe u = Universe.get();
        if (u == null || u.getWorlds() == null) return null;
        World w = u.getWorlds().get(ONEBLOCK_WORLD_NAME);
        if (w != null) return w;
        for (World world : u.getWorlds().values()) {
            if (ONEBLOCK_WORLD_NAME.equals(world.getName())) return world;
        }
        return null;
    }

    private OneblockManager() {}

    public synchronized void initialize() {
        loadBlockProgression();
        load();
        int buildLimit = PluginConfig.getInstance().getBuildLimit();
        if (buildLimit != MAX_EXPAND_SIZE && !cache.isEmpty()) {
            logger.at(Level.WARNING).log("Plugin config buildLimit is " + buildLimit + " but islands already exist. Consider setting buildLimit in data/plugin_config.yaml BEFORE creating the first islands to avoid protection issues.");
        }
        startSaveThread();
    }

    public void shutdown() {
        if (saveThread != null && saveThread.isAlive()) {
            saveThread.interrupt();
        }
        save();
    }

    private String getDataPath() {
        return FileUtils.MAIN_PATH + File.separator + "data" + File.separator + "oneblock.json";
    }

    private String getBlocksConfigPath() {
        return FileUtils.MAIN_PATH + File.separator + "data" + File.separator + "oneblock_blocks.yml";
    }

    /** Load phases from oneblock_blocks.yml (data dir or bundled resource). Copies default to data/ if missing. */
    private void loadBlockProgression() {
        List<OneblockPhaseConfig> loaded = new ArrayList<>();
        File dataDir = new File(FileUtils.MAIN_PATH + File.separator + "data");
        if (!dataDir.exists()) dataDir.mkdirs();
        File dataFile = new File(getBlocksConfigPath());
        if (!dataFile.exists()) {
            try (var in = getClass().getResourceAsStream("/oneblock_blocks.yml")) {
                if (in != null) {
                    java.nio.file.Files.copy(in, dataFile.toPath());
                    logger.at(Level.INFO).log("Created data/oneblock_blocks.yml from default. Edit it to change phases and blocks.");
                }
            } catch (Exception e) {
                logger.at(Level.WARNING).log("Could not copy oneblock_blocks.yml to data: " + (e.getMessage() != null ? e.getMessage() : ""));
            }
        }
        if (dataFile.exists()) {
            try (BufferedReader r = Files.newBufferedReader(dataFile.toPath(), StandardCharsets.UTF_8)) {
                parsePhases(r, loaded);
            } catch (IOException e) {
                logger.at(Level.WARNING).log("Failed to read oneblock_blocks.yml: " + e.getMessage());
            }
        }
        if (loaded.isEmpty()) {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(
                    getClass().getResourceAsStream("/oneblock_blocks.yml"), StandardCharsets.UTF_8))) {
                parsePhases(r, loaded);
            } catch (Exception e) {
                logger.at(Level.FINE).log("Using default block progression (no oneblock_blocks.yml)");
            }
        }
        if (loaded.isEmpty()) {
            List<String> defaultBlocks = new ArrayList<>();
            Collections.addAll(defaultBlocks, DEFAULT_BLOCK_PROGRESSION);
            loaded.add(new OneblockPhaseConfig(999_999, defaultBlocks));
        }
        phases = Collections.unmodifiableList(loaded);
        buildPhaseStartBreakCount();
        logger.at(Level.INFO).log("Oneblock phases loaded: " + phases.size() + " phases.");
    }

    private void buildPhaseStartBreakCount() {
        int[] start = new int[phases.size() + 1];
        int cum = 0;
        for (int i = 0; i < phases.size(); i++) {
            start[i] = cum;
            cum += phases.get(i).getObjective();
        }
        start[phases.size()] = cum;
        phaseStartBreakCount = start;
    }

    /** Parse YAML: phase_N:, objective: X, blocks: then - BlockId lines. Supports "objective" or "objetive". */
    private void parsePhases(BufferedReader r, List<OneblockPhaseConfig> out) throws IOException {
        String line;
        int currentObjective = 100;
        List<String> currentBlocks = new ArrayList<>();
        boolean inBlocks = false;
        while ((line = r.readLine()) != null) {
            String trimmed = line.trim();
            if (trimmed.startsWith("#") || trimmed.isEmpty()) continue;
            if (trimmed.matches("phase_\\d+\\s*:?")) {
                if (!currentBlocks.isEmpty() || !out.isEmpty()) {
                    if (currentBlocks.isEmpty()) {
                        if (!out.isEmpty()) {
                            currentBlocks = new ArrayList<>(out.get(out.size() - 1).getBlocks());
                        } else {
                            Collections.addAll(currentBlocks, DEFAULT_BLOCK_PROGRESSION);
                        }
                    }
                    out.add(new OneblockPhaseConfig(currentObjective, new ArrayList<>(currentBlocks)));
                }
                currentObjective = 100;
                currentBlocks = new ArrayList<>();
                inBlocks = false;
                continue;
            }
            if (trimmed.toLowerCase().startsWith("objective:") || trimmed.toLowerCase().startsWith("objetive:")) {
                String num = trimmed.replaceFirst("(?i)^(objective|objetive)\\s*:\\s*", "").trim();
                try {
                    currentObjective = Math.max(1, Integer.parseInt(num));
                } catch (NumberFormatException ignored) {}
                continue;
            }
            if (trimmed.equalsIgnoreCase("blocks:")) {
                inBlocks = true;
                continue;
            }
            if (inBlocks && trimmed.startsWith("- ")) {
                String id = trimmed.substring(2).trim();
                if (!id.isEmpty() && !currentBlocks.contains(id)) currentBlocks.add(id);
            }
        }
        if (!currentBlocks.isEmpty() || !out.isEmpty()) {
            if (currentBlocks.isEmpty() && !out.isEmpty()) {
                currentBlocks = new ArrayList<>(out.get(out.size() - 1).getBlocks());
            }
            if (currentBlocks.isEmpty()) {
                Collections.addAll(currentBlocks, DEFAULT_BLOCK_PROGRESSION);
            }
            out.add(new OneblockPhaseConfig(currentObjective, new ArrayList<>(currentBlocks)));
        }
    }

    /** Phase index for this break count (0-based). Last phase if over all objectives. */
    public int getPhaseIndex(int breakCount) {
        int[] start = phaseStartBreakCount;
        for (int i = phases.size() - 1; i >= 0; i--) {
            if (breakCount >= start[i]) return Math.min(i, phases.size() - 1);
        }
        return 0;
    }

    /** Progress info for HUD: phase index, objective for current phase, mined in current phase, total mined. */
    public ProgressInfo getProgressInfo(UUID playerUUID) {
        OneblockStorage.IslandEntry e = cache.get(playerUUID);
        int total = e == null ? 0 : e.breakCount;
        int phaseIdx = getPhaseIndex(total);
        int[] start = phaseStartBreakCount;
        int phaseStart = phaseIdx < start.length ? start[phaseIdx] : 0;
        int objective = phaseIdx < phases.size() ? phases.get(phaseIdx).getObjective() : 0;
        int minedInPhase = total - phaseStart;
        return new ProgressInfo(phaseIdx, objective, minedInPhase, total);
    }

    public static final class ProgressInfo {
        public final int phaseIndex;
        public final int phaseObjective;
        public final int minedInPhase;
        public final int totalMined;

        public ProgressInfo(int phaseIndex, int phaseObjective, int minedInPhase, int totalMined) {
            this.phaseIndex = phaseIndex;
            this.phaseObjective = phaseObjective;
            this.minedInPhase = minedInPhase;
            this.totalMined = totalMined;
        }

        public float getProgressPercent() {
            if (phaseObjective <= 0) return 1f;
            return Math.max(0f, Math.min(1f, (float) minedInPhase / phaseObjective));
        }
    }

    private List<String> getBlocksForPhase(int phaseIndex) {
        if (phases.isEmpty()) {
            List<String> def = new ArrayList<>();
            Collections.addAll(def, DEFAULT_BLOCK_PROGRESSION);
            return def;
        }
        int idx = Math.max(0, Math.min(phaseIndex, phases.size() - 1));
        return phases.get(idx).getBlocks();
    }

    private void load() {
        try {
            FileUtils.ensureMainDirectory();
            File dataDir = new File(FileUtils.MAIN_PATH + File.separator + "data");
            if (!dataDir.exists()) {
                dataDir.mkdirs();
            }
            File f = new File(getDataPath());
            if (f.exists()) {
                OneblockStorage loaded = RawJsonReader.readSync(f.toPath(), OneblockStorage.CODEC, logger);
                if (loaded != null) {
                    storage = loaded;
                    if (storage.getIslands() != null) {
                        cache.clear();
                        cache.putAll(storage.getIslands());
                    }
                    logger.at(Level.INFO).log("Oneblock data loaded: " + cache.size() + " islands.");
                }
            }
        } catch (IOException e) {
            logger.at(Level.WARNING).log("Failed to load oneblock data: " + e.getMessage());
        }
    }

    private void save() {
        try {
            if (storage == null) return;
            storage.setIslands(new java.util.HashMap<>(cache));
            storage.setNextIslandIndex(this.storage.getNextIslandIndex());
            File f = new File(getDataPath());
            f.getParentFile().mkdirs();
            BsonUtil.writeSync(f.toPath(), OneblockStorage.CODEC, storage, logger);
        } catch (Exception e) {
            logger.at(Level.WARNING).log("Failed to save oneblock data: " + e.getMessage());
        }
    }

    private void startSaveThread() {
        saveThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(30_000);
                    if (dirty) {
                        dirty = false;
                        save();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "Oneblock-Save");
        saveThread.setDaemon(true);
        saveThread.start();
    }

    /** Returns the island entry for this player, or null if not yet created. */
    public OneblockStorage.IslandEntry getIsland(UUID playerUUID) {
        return cache.get(playerUUID);
    }

    /** Gets or creates island for player. Returns island entry; baseX, baseZ are the oneblock position. */
    public OneblockStorage.IslandEntry getOrCreateIsland(UUID playerUUID) {
        OneblockStorage.IslandEntry entry = cache.get(playerUUID);
        if (entry != null) {
            return entry;
        }
        synchronized (this) {
            entry = cache.get(playerUUID);
            if (entry != null) return entry;
            int idx = storage.getNextIslandIndex();
            int baseX = (idx % 100) * ISLAND_SPACING;
            int baseZ = (idx / 100) * ISLAND_SPACING;
            entry = new OneblockStorage.IslandEntry(playerUUID, baseX, baseZ, 0);
            cache.put(playerUUID, entry);
            storage.setNextIslandIndex(idx + 1);
            dirty = true;
        }
        return entry;
    }

    /** Oneblock block position for a player (center of island). */
    public int getOneblockX(UUID playerUUID) {
        OneblockStorage.IslandEntry e = getIsland(playerUUID);
        return e == null ? 0 : e.baseX;
    }

    public int getOneblockZ(UUID playerUUID) {
        OneblockStorage.IslandEntry e = getIsland(playerUUID);
        return e == null ? 0 : e.baseZ;
    }

    /** Check if (x, y, z) is the oneblock for this player. */
    public boolean isOneblockPosition(UUID playerUUID, int x, int y, int z) {
        OneblockStorage.IslandEntry e = getIsland(playerUUID);
        if (e == null) return false;
        return x == e.baseX && y == OB_Y && z == e.baseZ;
    }

    /** Half-size of island from config (e.g. buildLimit 100 = 50 blocks each side). */
    private int getHalfBuildLimit() {
        return PluginConfig.getInstance().getHalfBuildLimit();
    }

    /** Returns owner UUID whose island contains (x, z), or null if not inside any island. */
    public UUID getOwnerAtPosition(int x, int z) {
        int half = getHalfBuildLimit();
        for (java.util.Map.Entry<UUID, OneblockStorage.IslandEntry> e : cache.entrySet()) {
            OneblockStorage.IslandEntry isle = e.getValue();
            if (x >= isle.baseX - half && x <= isle.baseX + half - 1
                    && z >= isle.baseZ - half && z <= isle.baseZ + half - 1) {
                return e.getKey();
            }
        }
        return null;
    }

    /** True if (x, z) is inside the given player's island (buildLimit x buildLimit from config). */
    public boolean isInOwnIsland(UUID playerUUID, int x, int z) {
        UUID owner = getOwnerAtPosition(x, z);
        return playerUUID.equals(owner);
    }

    /** True if the player can break/place/use at (x, z): own island or creative. */
    public boolean isAllowedToInteract(UUID playerUUID, int x, int z, boolean isCreative) {
        if (isCreative) return true;
        return isInOwnIsland(playerUUID, x, z);
    }

    /** Find owner UUID whose oneblock is at (x, y, z), or null. */
    public UUID getOwnerAt(int x, int y, int z) {
        if (y != OB_Y) return null;
        for (java.util.Map.Entry<UUID, OneblockStorage.IslandEntry> e : cache.entrySet()) {
            OneblockStorage.IslandEntry isle = e.getValue();
            if (isle.baseX == x && isle.baseZ == z) {
                return e.getKey();
            }
        }
        return null;
    }

    /** Mark that the initial oneblock has been placed for this player (so /is or /ob won't place it again). */
    public void markInitialBlockPlaced(UUID playerUUID) {
        OneblockStorage.IslandEntry e = cache.get(playerUUID);
        if (e != null && !e.initialBlockPlaced) {
            e.initialBlockPlaced = true;
            dirty = true;
        }
    }

    /** Record a break and return the block ID to place next. Uses current phase blocks; advancing phase when objective is reached. */
    public String recordBreakAndGetNextBlock(UUID playerUUID) {
        OneblockStorage.IslandEntry e = cache.get(playerUUID);
        if (e == null) return getBlockForTier(0);
        e.breakCount++;
        dirty = true;
        return getBlockForTier(e.breakCount);
    }

    /** Returns a random block ID from the current phase's blocks for this break count. */
    public String getBlockForTier(int breakCount) {
        int phaseIdx = getPhaseIndex(breakCount);
        List<String> blocks = getBlocksForPhase(phaseIdx);
        if (blocks.isEmpty()) return DEFAULT_BLOCK_PROGRESSION[0];
        return blocks.get(ThreadLocalRandom.current().nextInt(blocks.size()));
    }

    /** Schedule regeneration of the oneblock using the server "block set" command. */
    public void scheduleRegenerate(World world, int x, int y, int z, String blockId) {
        if (world == null) return;
        world.execute(() -> placeBlockViaCommand(world, x, y, z, blockId));
    }

    /** Place a block using the server command: block set x y z BlockId --world=dimension */
    private void placeBlockViaCommand(World world, int x, int y, int z, String blockId) {
        try {
            String worldName = world.getName();
            if (worldName == null || worldName.isEmpty()) worldName = "default";
            String setBlockCommand = "block set " + x + " " + y + " " + z + " " + blockId + " --world=" + worldName;
            CommandManager.get().handleCommand(ConsoleSender.INSTANCE, setBlockCommand);
        } catch (Throwable t) {
            logger.at(Level.WARNING).log("placeBlock (block set command): " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }
}
