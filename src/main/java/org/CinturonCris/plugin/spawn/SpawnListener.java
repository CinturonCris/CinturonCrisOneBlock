package org.CinturonCris.plugin.spawn;

import org.CinturonCris.plugin.util.MessageConfig;
import org.CinturonCris.plugin.util.MessageHelper;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Objects;
import java.util.UUID;

/**
 * On first join, teleports the player to the spawn point (if set) and shows the first-join message.
 */
public final class SpawnListener {

    private final SpawnManager spawnManager;

    public SpawnListener(SpawnManager spawnManager) {
        this.spawnManager = spawnManager;
    }

    public void onPlayerReady(PlayerReadyEvent event) {
        Player player = event.getPlayer();
        if (player == null) return;

        PlayerRef playerRef = player.getPlayerRef();
        if (playerRef == null) return;

        UUID uuid = playerRef.getUuid();
        if (uuid == null) return;

        if (spawnManager.hasFirstJoined(uuid)) return;

        SpawnStorage.SpawnData spawnData = spawnManager.getSpawn();
        if (spawnData == null) return;

        World targetWorld = getWorldByName(spawnData.worldName);
        if (targetWorld == null) return;

        spawnManager.markFirstJoined(uuid);

        World runOnWorld = player.getWorld();
        if (runOnWorld == null) runOnWorld = targetWorld;

        runOnWorld.execute(() -> {
            try {
                Ref<EntityStore> ref = player.getReference();
                if (ref == null || !ref.isValid()) return;
                Store<EntityStore> store = ref.getStore();
                PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
                if (pr == null) return;

                Vector3d position = new Vector3d(spawnData.x, spawnData.y, spawnData.z);
                Vector3f rotation = new Vector3f(spawnData.yaw, spawnData.pitch, 0f);
                store.putComponent(ref, Teleport.getComponentType(), new Teleport(targetWorld, position, rotation));

                String msg = MessageConfig.getInstance().getMessage("spawn_first_join_teleported");
                if (msg != null && !msg.isEmpty()) {
                    player.sendMessage(MessageHelper.success(msg));
                }
            } catch (Exception ignored) {
            }
        });
    }

    private static World getWorldByName(String worldName) {
        Universe u = Universe.get();
        if (u == null || u.getWorlds() == null) return null;
        World w = u.getWorlds().get(worldName);
        if (w != null) return w;
        for (World world : u.getWorlds().values()) {
            if (Objects.equals(worldName, world.getName())) return world;
        }
        return null;
    }
}
