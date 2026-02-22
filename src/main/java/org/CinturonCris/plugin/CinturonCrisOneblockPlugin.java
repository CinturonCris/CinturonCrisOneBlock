package org.CinturonCris.plugin;

import org.CinturonCris.plugin.commands.ComercioCommand;
import org.CinturonCris.plugin.commands.EcoCommand;
import org.CinturonCris.plugin.commands.DineroCommand;
import org.CinturonCris.plugin.commands.OneblockCommand;
import org.CinturonCris.plugin.commands.SpawnCommand;
import org.CinturonCris.plugin.oneblock.OneblockBreakHandler;
import org.CinturonCris.plugin.oneblock.OneblockManager;
import org.CinturonCris.plugin.oneblock.OneblockPlaceBlockHandler;
import org.CinturonCris.plugin.oneblock.OneblockProgressTickSystem;
import org.CinturonCris.plugin.oneblock.OneblockUseBlockHandler;
import org.CinturonCris.plugin.config.PluginConfig;
import org.CinturonCris.plugin.pickup.BetterPickupSystem;
import org.CinturonCris.plugin.economy.EconomyManager;
import org.CinturonCris.plugin.economy.PlaytimeRewardManager;
import org.CinturonCris.plugin.scoreboard.NexusProteccionesScoreboardService;
import org.CinturonCris.plugin.scoreboard.NexusProteccionesScoreboardConfig;
import org.CinturonCris.plugin.scoreboard.ScoreboardCommand;
import org.CinturonCris.plugin.spawn.SpawnManager;
import org.CinturonCris.plugin.spawn.SpawnListener;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.event.EventBus;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import java.util.logging.Level;

public class CinturonCrisOneblockPlugin extends JavaPlugin {

    private static CinturonCrisOneblockPlugin instance;
    private NexusProteccionesScoreboardService scoreboardService;
    private SpawnManager spawnManager;

    public CinturonCrisOneblockPlugin(@NonNullDecl JavaPluginInit init) {
        super(init);
        instance = this;
    }

    public static CinturonCrisOneblockPlugin getInstance() {
        return instance;
    }

    @Override
    protected void setup() {
        super.setup();

        this.getCommandRegistry().registerCommand(new ComercioCommand());
        this.getCommandRegistry().registerCommand(new DineroCommand());
        this.getCommandRegistry().registerCommand(new EcoCommand());
        this.getCommandRegistry().registerCommand(new OneblockCommand());
        this.spawnManager = new SpawnManager(this.getDataDirectory());
        CommandManager.get().register(new SpawnCommand(this.spawnManager));
        HytaleServer.get().getEventBus().registerGlobal(PlayerReadyEvent.class, new SpawnListener(this.spawnManager)::onPlayerReady);
        this.getEntityStoreRegistry().registerSystem(new OneblockBreakHandler());
        this.getEntityStoreRegistry().registerSystem(new OneblockPlaceBlockHandler());
        this.getEntityStoreRegistry().registerSystem(new OneblockUseBlockHandler());
        this.getEntityStoreRegistry().registerSystem(new OneblockProgressTickSystem());
        this.getEntityStoreRegistry().registerSystem(new BetterPickupSystem());

        try {
            NexusProteccionesScoreboardConfig scoreboardConfig = NexusProteccionesScoreboardConfig.load(this.getDataDirectory());
            this.scoreboardService = new NexusProteccionesScoreboardService(scoreboardConfig);
            CommandManager.get().register(new ScoreboardCommand(this.scoreboardService, scoreboardConfig));
            EventBus bus = HytaleServer.get().getEventBus();
            bus.registerGlobal(PlayerConnectEvent.class, this.scoreboardService::handlePlayerConnect);
            bus.registerGlobal(PlayerReadyEvent.class, this.scoreboardService::handlePlayerReady);
            bus.registerGlobal(PlayerDisconnectEvent.class, this.scoreboardService::handlePlayerDisconnect);
            this.scoreboardService.start();
            this.getLogger().at(Level.INFO).log("Scoreboard initialized with refresh " + scoreboardConfig.refreshMillis() + " ms.");
        } catch (Exception e) {
            this.getLogger().at(Level.WARNING).log("Error initializing scoreboard: " + e.getMessage());
        }

        PluginConfig.getInstance();
        OneblockManager.getInstance().initialize();
        EconomyManager.getInstance().initialize();
        PlaytimeRewardManager.getInstance().initialize();

        this.getEventRegistry().registerGlobal(PlayerConnectEvent.class, (event) -> {
            PlaytimeRewardManager.getInstance().onPlayerConnect(event.getPlayerRef(), event.getWorld());
        });
        this.getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, (event) -> {
            if (event.getPlayerRef() != null) {
                PlaytimeRewardManager.getInstance().onPlayerDisconnect(event.getPlayerRef().getUuid());
            }
        });

        this.getLogger().at(Level.INFO).log("CinturonCrisOneblock initialized successfully!");
    }

    @Override
    protected void shutdown() {
        if (this.scoreboardService != null) {
            this.scoreboardService.stop();
        }
        OneblockManager.getInstance().shutdown();
        EconomyManager.getInstance().shutdown();
        PlaytimeRewardManager.getInstance().shutdown();
        super.shutdown();
    }
}
