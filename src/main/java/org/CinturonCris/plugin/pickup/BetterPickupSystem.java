package org.CinturonCris.plugin.pickup;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.OrderPriority;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerItemEntityPickupSystem;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.lang.reflect.Field;
import java.util.Set;

import javax.annotation.Nonnull;

/**
 * Increases item pickup range so dropped blocks (e.g. in void oneblock) are easier to collect.
 */
public class BetterPickupSystem extends EntityTickingSystem<EntityStore> {

    private static Field PICKUP_RANGE_FIELD;
    private static final float PICKUP_RANGE_MULTIPLIER = 2.5f;

    @Nonnull
    private final Query<EntityStore> query = Query.and(ItemComponent.getComponentType());

    public BetterPickupSystem() {
        try {
            PICKUP_RANGE_FIELD = ItemComponent.class.getDeclaredField("pickupRange");
            PICKUP_RANGE_FIELD.setAccessible(true);
        } catch (Exception ignored) {
        }
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return query;
    }

    @Override
    public boolean isParallel(int chunkSize, int taskCount) {
        return false;
    }

    @Nonnull
    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency(Order.BEFORE, PlayerItemEntityPickupSystem.class, OrderPriority.CLOSEST));
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        ItemComponent item = (ItemComponent) chunk.getComponent(index, ItemComponent.getComponentType());
        if (item == null || PICKUP_RANGE_FIELD == null) return;
        try {
            float current = PICKUP_RANGE_FIELD.getFloat(item);
            if (current < 0f) {
                float originalRadius = item.getPickupRadius(commandBuffer);
                PICKUP_RANGE_FIELD.setFloat(item, originalRadius * PICKUP_RANGE_MULTIPLIER);
            }
        } catch (Exception ignored) {
        }
    }
}
