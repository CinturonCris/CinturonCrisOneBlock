package org.CinturonCris.plugin.oneblock;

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
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Set;

/**
 * In CrisOneblock world: only allow using blocks inside the player's own 100x100 island.
 */
public class OneblockUseBlockHandler extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {

    public OneblockUseBlockHandler() {
        super(UseBlockEvent.Pre.class);
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> archetypeChunk, @Nonnull Store<EntityStore> store,
                       @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull UseBlockEvent.Pre event) {
        if (event.isCancelled()) return;

        World world = store.getExternalData() != null ? store.getExternalData().getWorld() : null;
        if (world == null || !OneblockManager.ONEBLOCK_WORLD_NAME.equals(world.getName())) return;

        Ref<EntityStore> ref = archetypeChunk.getReferenceTo(index);
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
        if (playerRef == null || player == null) return;

        int x = event.getTargetBlock().getX();
        int z = event.getTargetBlock().getZ();

        OneblockManager manager = OneblockManager.getInstance();
        boolean isCreative = player.getGameMode() == GameMode.Creative;
        if (!manager.isAllowedToInteract(playerRef.getUuid(), x, z, isCreative)) {
            event.setCancelled(true);
            player.sendMessage(MessageHelper.error("You cannot interact with blocks in another player's island."));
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
