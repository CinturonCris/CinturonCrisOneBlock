package org.CinturonCris.plugin.oneblock;

import org.CinturonCris.plugin.util.MessageConfig;
import org.CinturonCris.plugin.config.PluginConfig;
import org.CinturonCris.plugin.util.MessageHelper;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.RootDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.BreakBlockEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;

/**
 * In CrisOneblock world: only owner can break blocks in their 100x100 island; oneblock regeneration.
 */
public class OneblockBreakHandler extends EntityEventSystem<EntityStore, BreakBlockEvent> {

    public OneblockBreakHandler() {
        super(BreakBlockEvent.class);
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> archetypeChunk, @Nonnull Store<EntityStore> store,
                      @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull BreakBlockEvent event) {
        if (event.isCancelled()) return;

        var targetBlock = event.getTargetBlock();
        if (targetBlock == null) return;

        int x = targetBlock.getX();
        int y = targetBlock.getY();
        int z = targetBlock.getZ();

        World world = store.getExternalData() != null ? store.getExternalData().getWorld() : null;
        if (world == null || !OneblockManager.ONEBLOCK_WORLD_NAME.equals(world.getName())) return;

        OneblockManager manager = OneblockManager.getInstance();
        Ref<EntityStore> ref = archetypeChunk.getReferenceTo(index);
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
        if (playerRef == null || player == null) return;

        boolean isCreative = player.getGameMode() == GameMode.Creative;
        if (!manager.isAllowedToInteract(playerRef.getUuid(), x, z, isCreative)) {
            event.setCancelled(true);
            int limit = PluginConfig.getInstance().getBuildLimit();
            player.sendMessage(MessageHelper.error("You cannot break blocks in another player's island. Build limit: " + limit + "x" + limit + " around your oneblock."));
            return;
        }

        UUID owner = manager.getOwnerAt(x, y, z);
        if (owner == null) return;

        OneblockStorage.IslandEntry entry = manager.getIsland(owner);
        int breakCountBefore = entry != null ? entry.breakCount : 0;
        int phaseBefore = manager.getPhaseIndex(breakCountBefore);

        String nextBlockId = manager.recordBreakAndGetNextBlock(owner);
        manager.scheduleRegenerate(world, x, y, z, nextBlockId);

        entry = manager.getIsland(owner);
        if (entry != null) {
            int phaseAfter = manager.getPhaseIndex(entry.breakCount);
            if (phaseAfter > phaseBefore && playerRef.getUuid().equals(owner)) {
                player.sendMessage(MessageHelper.success(MessageConfig.getInstance().getMessage("phase_unlocked", phaseAfter + 1)));
            }
        }
    }

    @Nullable
    @Override
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }

    @NonNullDecl
    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Collections.singleton(RootDependency.first());
    }
}
