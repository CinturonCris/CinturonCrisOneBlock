package org.CinturonCris.plugin.economy;

import org.CinturonCris.plugin.util.FileUtils;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.util.BsonUtil;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class EconomyManager {
    private static EconomyManager INSTANCE;
    
    private final Map<UUID, Long> balances = new ConcurrentHashMap<>();
    private boolean isDirty = false;
    private final HytaleLogger logger = HytaleLogger.getLogger();
    private Thread savingThread;
    private boolean initialized = false;

    public static synchronized EconomyManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new EconomyManager();
        }
        return INSTANCE;
    }

    private EconomyManager() {
        // No inicializar aquí, esperar a que se llame initialize()
    }
    
    public synchronized void initialize() {
        if (initialized) {
            return;
        }
        loadMoney();
        startSavingThread();
        initialized = true;
    }

    private String getMoneyPath() {
        if (FileUtils.MAIN_PATH == null) {
            throw new IllegalStateException("FileUtils.MAIN_PATH no está inicializado");
        }
        return FileUtils.MAIN_PATH + File.separator + "data" + File.separator + "money.json";
    }

    private void loadMoney() {
        try {
            if (FileUtils.MAIN_PATH == null) {
                logger.at(Level.WARNING).log("FileUtils.MAIN_PATH es null, no se puede cargar el dinero");
                return;
            }
            
            FileUtils.ensureMainDirectory();
            File dataDir = new File(FileUtils.MAIN_PATH + File.separator + "data");
            if (!dataDir.exists()) {
                dataDir.mkdirs();
            }
            
            var moneyFile = FileUtils.ensureFile(getMoneyPath(), "{}");
            var loadedStorage = RawJsonReader.readSync(moneyFile.toPath(), MoneyStorage.CODEC, logger);
            
            if (loadedStorage != null && loadedStorage.getBalances() != null) {
                balances.putAll(loadedStorage.getBalances());
                logger.at(Level.INFO).log("Dinero cargado para " + balances.size() + " jugadores");
            }
        } catch (IOException e) {
            logger.at(Level.SEVERE).log("ERROR AL CARGAR ARCHIVO DE DINERO: " + e.getMessage());
        }
    }

    private void saveMoney() {
        try {
            if (FileUtils.MAIN_PATH == null) {
                logger.at(Level.WARNING).log("FileUtils.MAIN_PATH es null, no se puede guardar el dinero");
                return;
            }
            
            FileUtils.ensureMainDirectory();
            File dataDir = new File(FileUtils.MAIN_PATH + File.separator + "data");
            if (!dataDir.exists()) {
                dataDir.mkdirs();
            }
            
            var moneyFile = FileUtils.ensureFile(getMoneyPath(), "{}");
            var storage = new MoneyStorage();
            storage.setBalances(new HashMap<>(balances));
            BsonUtil.writeSync(moneyFile.toPath(), MoneyStorage.CODEC, storage, logger);
            isDirty = false;
        } catch (IOException e) {
            logger.at(Level.SEVERE).log("ERROR AL GUARDAR ARCHIVO DE DINERO: " + e.getMessage());
        }
    }

    private void startSavingThread() {
        savingThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(30000); // Guardar cada 30 segundos
                    if (isDirty) {
                        saveMoney();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        savingThread.setDaemon(true);
        savingThread.start();
    }

    public long getBalance(UUID playerUUID) {
        ensureInitialized();
        return balances.getOrDefault(playerUUID, 0L);
    }

    public void setBalance(UUID playerUUID, long amount) {
        ensureInitialized();
        if (amount < 0) {
            amount = 0;
        }
        balances.put(playerUUID, amount);
        isDirty = true;
    }

    public void addMoney(UUID playerUUID, long amount) {
        ensureInitialized();
        if (amount < 0) {
            return;
        }
        long current = getBalance(playerUUID);
        setBalance(playerUUID, current + amount);
    }

    public boolean removeMoney(UUID playerUUID, long amount) {
        ensureInitialized();
        if (amount < 0) {
            return false;
        }
        long current = getBalance(playerUUID);
        if (current < amount) {
            return false;
        }
        setBalance(playerUUID, current - amount);
        return true;
    }

    public void resetBalance(UUID playerUUID) {
        ensureInitialized();
        setBalance(playerUUID, 0L);
    }
    
    private void ensureInitialized() {
        if (!initialized) {
            initialize();
        }
    }

    public void shutdown() {
        if (savingThread != null && savingThread.isAlive()) {
            savingThread.interrupt();
        }
        if (isDirty) {
            saveMoney();
        }
    }
}
