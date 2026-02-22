package org.CinturonCris.plugin.oneblock;

import com.buuz135.mhud.MultipleHUD;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tick system that updates the Oneblock progress HUD for players in the Oneblock world.
 * Uses MultipleHUD with slot "OneblockProgress" so it does not replace the scoreboard (slot "CinturonCrisOneblock").
 */
public final class OneblockProgressTickSystem extends EntityTickingSystem<EntityStore> {

    /** Slot name for MultipleHUD; must be different from "CinturonCrisOneblock" (scoreboard). */
    private static final String HUD_SLOT = "OneblockProgress";

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private final Query<EntityStore> query = Query.and(Player.getComponentType(), PlayerRef.getComponentType());
    private final Map<UUID, OneblockProgressHud> hudByPlayer = new HashMap<>();

    @Override
    public Query<EntityStore> getQuery() {
        return query;
    }

    @Override
    public boolean isParallel(int archetype, int archetypeChunkIndex) {
        return false;
    }

    @Override
    public void tick(float delta, int index, ArchetypeChunk<EntityStore> archetypeChunk,
                     Store<EntityStore> store, CommandBuffer<EntityStore> commandBuffer) {
        try {
            Ref<EntityStore> playerRef = archetypeChunk.getReferenceTo(index);
            PlayerRef pref = store.getComponent(playerRef, PlayerRef.getComponentType());
            Player player = store.getComponent(playerRef, Player.getComponentType());
            if (pref == null || !pref.isValid() || player == null) return;

            World world = store.getExternalData() != null ? store.getExternalData().getWorld() : null;
            boolean inOneblockWorld = world != null && OneblockManager.ONEBLOCK_WORLD_NAME.equals(world.getName());

            UUID playerId = pref.getUuid();
            OneblockProgressHud hud = hudByPlayer.computeIfAbsent(playerId, k -> new OneblockProgressHud(pref));

            if (inOneblockWorld) {
                OneblockManager.ProgressInfo info = OneblockManager.getInstance().getProgressInfo(playerId);
                hud.setProgressFromInfo(info);
            } else {
                hud.hideProgress();
            }

            try {
                MultipleHUD.getInstance().setCustomHud(player, pref, HUD_SLOT, hud);
            } catch (Exception e) {
                LOGGER.atWarning().log("Failed to set Oneblock progress HUD for player %s: %s", playerId, e.getMessage());
            }
        } catch (Throwable t) {
            LOGGER.atSevere().log("OneblockProgressTickSystem error: %s", t.getMessage());
        }
    }
}
