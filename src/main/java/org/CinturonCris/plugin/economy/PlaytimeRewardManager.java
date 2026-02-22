package org.CinturonCris.plugin.economy;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.BsonUtil;
import com.hypixel.hytale.server.core.Message;
import java.awt.Color;
import org.CinturonCris.plugin.util.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public class PlaytimeRewardManager {
    private static PlaytimeRewardManager INSTANCE;
    
    private final Map<UUID, Long> playtimeStart = new ConcurrentHashMap<>(); // Tiempo de inicio de sesión actual
    private final Map<UUID, Long> accumulatedPlaytime = new ConcurrentHashMap<>(); // Tiempo acumulado en esta sesión
    private final Map<UUID, Boolean> welcomeBonusGiven = new ConcurrentHashMap<>(); // Si ya recibió el regalo inicial
    private boolean isDirty = false;
    private final HytaleLogger logger = HytaleLogger.getLogger();
    private boolean initialized = false;
    
    private static final long WELCOME_BONUS = 120L;
    private static final long PLAYTIME_REWARD = 100L;
    private static final long PLAYTIME_INTERVAL = 30L * 60L * 1000L; // 30 minutos en milisegundos
    
    public static synchronized PlaytimeRewardManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new PlaytimeRewardManager();
        }
        return INSTANCE;
    }
    
    private PlaytimeRewardManager() {
        // No inicializar aquí, esperar a que se llame initialize()
    }
    
    public synchronized void initialize() {
        if (initialized) {
            return;
        }
        loadData();
        startRewardScheduler();
        initialized = true;
    }
    
    private String getDataPath() {
        if (FileUtils.MAIN_PATH == null) {
            throw new IllegalStateException("FileUtils.MAIN_PATH no está inicializado");
        }
        return FileUtils.MAIN_PATH + File.separator + "data" + File.separator + "playtime_rewards.json";
    }
    
    private void loadData() {
        try {
            if (FileUtils.MAIN_PATH == null) {
                logger.at(Level.WARNING).log("FileUtils.MAIN_PATH es null, no se puede cargar datos de playtime");
                return;
            }
            
            FileUtils.ensureMainDirectory();
            File dataDir = new File(FileUtils.MAIN_PATH + File.separator + "data");
            if (!dataDir.exists()) {
                dataDir.mkdirs();
            }
            
            var dataFile = FileUtils.ensureFile(getDataPath(), "{}");
            var loadedData = RawJsonReader.readSync(dataFile.toPath(), PlaytimeRewardData.CODEC, logger);
            
            if (loadedData != null) {
                Map<UUID, Boolean> loadedMap = loadedData.getWelcomeBonusGiven();
                if (loadedMap != null) {
                    welcomeBonusGiven.putAll(loadedMap);
                }
                logger.at(Level.INFO).log("Datos de playtime cargados para " + welcomeBonusGiven.size() + " jugadores");
            }
        } catch (IOException e) {
            logger.at(Level.SEVERE).log("ERROR AL CARGAR DATOS DE PLAYTIME: " + e.getMessage());
        }
    }
    
    private void saveData() {
        try {
            if (FileUtils.MAIN_PATH == null) {
                logger.at(Level.WARNING).log("FileUtils.MAIN_PATH es null, no se puede guardar datos de playtime");
                return;
            }
            
            FileUtils.ensureMainDirectory();
            File dataDir = new File(FileUtils.MAIN_PATH + File.separator + "data");
            if (!dataDir.exists()) {
                dataDir.mkdirs();
            }
            
            var dataFile = FileUtils.ensureFile(getDataPath(), "{}");
            var data = new PlaytimeRewardData();
            data.setWelcomeBonusGiven(new HashMap<>(welcomeBonusGiven));
            BsonUtil.writeSync(dataFile.toPath(), PlaytimeRewardData.CODEC, data, logger);
            isDirty = false;
        } catch (IOException e) {
            logger.at(Level.SEVERE).log("ERROR AL GUARDAR DATOS DE PLAYTIME: " + e.getMessage());
        }
    }
    
    private void startRewardScheduler() {
        // Verificar cada minuto si algún jugador ha alcanzado 30 minutos
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(() -> {
            try {
                checkAndRewardPlaytime();
            } catch (Exception e) {
                logger.at(Level.WARNING).log("Error en el scheduler de recompensas de playtime: " + e.getMessage());
            }
        }, 1L, 1L, TimeUnit.MINUTES);
        
        // Guardar datos cada 5 minutos
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(() -> {
            try {
                if (isDirty) {
                    saveData();
                }
            } catch (Exception e) {
                logger.at(Level.WARNING).log("Error al guardar datos de playtime: " + e.getMessage());
            }
        }, 5L, 5L, TimeUnit.MINUTES);
    }
    
    private void checkAndRewardPlaytime() {
        long currentTime = System.currentTimeMillis();
        
        for (Map.Entry<UUID, Long> entry : playtimeStart.entrySet().toArray(new Map.Entry[0])) {
            UUID playerUUID = entry.getKey();
            Long startTime = entry.getValue();
            
            if (startTime == null) {
                continue;
            }
            
            long sessionTime = currentTime - startTime;
            long totalAccumulated = accumulatedPlaytime.getOrDefault(playerUUID, 0L) + sessionTime;
            
            // Verificar si ha alcanzado 30 minutos acumulados
            if (totalAccumulated >= PLAYTIME_INTERVAL) {
                // Calcular cuántos intervalos de 30 minutos ha completado
                long intervals = totalAccumulated / PLAYTIME_INTERVAL;
                long rewardAmount = intervals * PLAYTIME_REWARD;
                
                // Dar recompensa
                EconomyManager.getInstance().addMoney(playerUUID, rewardAmount);
                
                // Enviar mensaje
                sendPlaytimeRewardMessage(playerUUID, PLAYTIME_REWARD);
                
                // Resetear tiempo acumulado (mantener el resto)
                totalAccumulated = totalAccumulated % PLAYTIME_INTERVAL;
                accumulatedPlaytime.put(playerUUID, totalAccumulated);
                
                // Reiniciar el tiempo de inicio de sesión
                playtimeStart.put(playerUUID, currentTime);
            } else {
                // Actualizar tiempo acumulado
                accumulatedPlaytime.put(playerUUID, totalAccumulated);
                // Reiniciar el tiempo de inicio de sesión
                playtimeStart.put(playerUUID, currentTime);
            }
        }
    }
    
    public void onPlayerConnect(PlayerRef playerRef, World world) {
        if (playerRef == null) {
            return;
        }
        
        UUID playerUUID = playerRef.getUuid();
        ensureInitialized();
        
        // Verificar si es la primera vez que se conecta
        if (!welcomeBonusGiven.getOrDefault(playerUUID, false)) {
            world.execute(() -> {
                EconomyManager.getInstance().addMoney(playerUUID, WELCOME_BONUS);
                welcomeBonusGiven.put(playerUUID, true);
                isDirty = true;
                
                // Enviar mensaje de bienvenida
                for (PlayerRef ref : world.getPlayerRefs()) {
                    if (ref.getUuid().equals(playerUUID)) {
                        Holder<EntityStore> holder = ref.getHolder();
                        if (holder != null) {
                            Player player = holder.getComponent(Player.getComponentType());
                            if (player != null) {
                                Message welcomeMsg = Message.empty();
                                welcomeMsg.insert(Message.raw("¡Bienvenido al servidor! Has recibido $"));
                                welcomeMsg.insert(Message.raw(String.valueOf(WELCOME_BONUS)).color(new Color(255, 215, 0))); // Dorado
                                welcomeMsg.insert(Message.raw(" de regalo."));
                                player.sendMessage(welcomeMsg);
                            }
                        }
                        break;
                    }
                }
            });
        }
        
        // Iniciar tracking de tiempo de juego
        playtimeStart.put(playerUUID, System.currentTimeMillis());
        accumulatedPlaytime.put(playerUUID, 0L);
    }
    
    public void onPlayerDisconnect(UUID playerUUID) {
        if (playerUUID == null) {
            return;
        }
        
        ensureInitialized();
        
        // Guardar tiempo acumulado antes de desconectarse
        Long startTime = playtimeStart.get(playerUUID);
        if (startTime != null) {
            long sessionTime = System.currentTimeMillis() - startTime;
            long currentAccumulated = accumulatedPlaytime.getOrDefault(playerUUID, 0L);
            accumulatedPlaytime.put(playerUUID, currentAccumulated + sessionTime);
        }
        
        // Limpiar datos de sesión
        playtimeStart.remove(playerUUID);
    }
    
    private void sendPlaytimeRewardMessage(UUID playerUUID, long amount) {
        // Buscar al jugador en todos los mundos
        Universe universe = Universe.get();
        if (universe != null) {
            for (World world : universe.getWorlds().values()) {
                for (PlayerRef ref : world.getPlayerRefs()) {
                    if (ref.getUuid().equals(playerUUID)) {
                        Holder<EntityStore> holder = ref.getHolder();
                        if (holder != null) {
                            Player player = holder.getComponent(Player.getComponentType());
                            if (player != null) {
                                Message message = Message.empty();
                                message.insert(Message.raw("Obtuviste $"));
                                message.insert(Message.raw(String.valueOf(amount)).color(new Color(255, 215, 0))); // Dorado
                                message.insert(Message.raw(" por 30 minutos de juego!"));
                                player.sendMessage(message);
                                return;
                            }
                        }
                    }
                }
            }
        }
    }
    
    private void ensureInitialized() {
        if (!initialized) {
            initialize();
        }
    }
    
    public void shutdown() {
        // Guardar datos antes de cerrar
        if (isDirty) {
            saveData();
        }
    }
    
    // Clase para almacenar datos persistentes
    private static class PlaytimeRewardData {
        public WelcomeBonusEntry[] entries;
        
        public PlaytimeRewardData() {
            this.entries = new WelcomeBonusEntry[0];
        }
        
        public Map<UUID, Boolean> getWelcomeBonusGiven() {
            Map<UUID, Boolean> result = new HashMap<>();
            if (entries != null) {
                for (WelcomeBonusEntry entry : entries) {
                    if (entry != null && entry.playerUUID != null) {
                        result.put(entry.playerUUID, entry.received);
                    }
                }
            }
            return result;
        }
        
        public void setWelcomeBonusGiven(Map<UUID, Boolean> map) {
            if (map == null || map.isEmpty()) {
                this.entries = new WelcomeBonusEntry[0];
                return;
            }
            WelcomeBonusEntry[] entriesArray = new WelcomeBonusEntry[map.size()];
            int i = 0;
            for (Map.Entry<UUID, Boolean> entry : map.entrySet()) {
                entriesArray[i++] = new WelcomeBonusEntry(entry.getKey(), entry.getValue());
            }
            this.entries = entriesArray;
        }
        
        public static final BuilderCodec<PlaytimeRewardData> CODEC =
                BuilderCodec.<PlaytimeRewardData>builder(
                                PlaytimeRewardData.class,
                                PlaytimeRewardData::new
                        )
                        .append(
                                new KeyedCodec<>("Entries",
                                        new ArrayCodec<>(WelcomeBonusEntry.CODEC, WelcomeBonusEntry[]::new)
                                ),
                                (data, entries, extraInfo) -> data.entries = entries != null ? entries : new WelcomeBonusEntry[0],
                                (data, extraInfo) -> data.entries != null ? data.entries : new WelcomeBonusEntry[0]
                        )
                        .add()
                        .build();
        
        private static class WelcomeBonusEntry {
            public UUID playerUUID;
            public boolean received;
            
            public WelcomeBonusEntry() {
                this.playerUUID = null;
                this.received = false;
            }
            
            public WelcomeBonusEntry(UUID playerUUID, boolean received) {
                this.playerUUID = playerUUID;
                this.received = received;
            }
            
            public static final BuilderCodec<WelcomeBonusEntry> CODEC =
                    BuilderCodec.<WelcomeBonusEntry>builder(
                                    WelcomeBonusEntry.class,
                                    WelcomeBonusEntry::new
                            )
                            .append(
                                    new KeyedCodec<>("PlayerUUID", Codec.STRING),
                                    (entry, uuidStr, extraInfo) -> entry.playerUUID = uuidStr != null && !uuidStr.isEmpty() ? UUID.fromString(uuidStr) : null,
                                    (entry, extraInfo) -> entry.playerUUID != null ? entry.playerUUID.toString() : ""
                            )
                            .add()
                            .append(
                                    new KeyedCodec<>("Received", Codec.BOOLEAN),
                                    (entry, received, extraInfo) -> entry.received = received,
                                    (entry, extraInfo) -> entry.received
                            )
                            .add()
                            .build();
        }
    }
}
