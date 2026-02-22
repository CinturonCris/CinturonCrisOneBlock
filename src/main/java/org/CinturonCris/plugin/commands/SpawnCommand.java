package org.CinturonCris.plugin.commands;

import org.CinturonCris.plugin.spawn.SpawnManager;
import org.CinturonCris.plugin.spawn.SpawnStorage;
import org.CinturonCris.plugin.util.MessageConfig;
import org.CinturonCris.plugin.util.MessageHelper;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * /spawn - teleport to spawn. /spawn setspawn - admin: set spawn at current location.
 */
public final class SpawnCommand extends AbstractAsyncCommand {

    private final SpawnManager spawnManager;

    public SpawnCommand(SpawnManager spawnManager) {
        super("spawn", "Teleport to the server spawn point");
        this.spawnManager = spawnManager;
        this.addSubCommand(new SetspawnSubCommand());
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext ctx) {
        if (!(ctx.sender() instanceof Player player)) {
            ctx.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("command_only_players")));
            return CompletableFuture.completedFuture(null);
        }

        SpawnStorage.SpawnData spawnData = spawnManager.getSpawn();
        if (spawnData == null) {
            ctx.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("spawn_not_set")));
            return CompletableFuture.completedFuture(null);
        }

        World targetWorld = getWorldByName(spawnData.worldName);
        if (targetWorld == null) {
            ctx.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("spawn_world_not_loaded", spawnData.worldName)));
            return CompletableFuture.completedFuture(null);
        }

        World runOnWorld = player.getWorld();
        if (runOnWorld == null) runOnWorld = targetWorld;
        final World world = runOnWorld;
        final Player p = player;
        final SpawnStorage.SpawnData data = spawnData;
        final World tWorld = targetWorld;

        CompletableFuture<Void> future = new CompletableFuture<>();
        world.execute(() -> {
            try {
                Ref<EntityStore> ref = p.getReference();
                if (ref == null || !ref.isValid()) {
                    p.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("you_are_not_in_world")));
                    future.complete(null);
                    return;
                }
                Store<EntityStore> store = ref.getStore();
                PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
                if (playerRef == null) {
                    p.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("could_not_get_player_ref")));
                    future.complete(null);
                    return;
                }
                Vector3d position = new Vector3d(data.x, data.y, data.z);
                Vector3f rotation = new Vector3f(data.yaw, data.pitch, 0f);
                store.putComponent(ref, Teleport.getComponentType(), new Teleport(tWorld, position, rotation));
                p.sendMessage(MessageHelper.success(MessageConfig.getInstance().getMessage("spawn_teleported")));
                future.complete(null);
            } catch (Exception e) {
                String err = e.getMessage() != null ? e.getMessage() : "unknown error";
                p.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("could_not_teleport", err)));
                future.completeExceptionally(e);
            }
        });
        return future;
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

    private final class SetspawnSubCommand extends AbstractCommand {
        SetspawnSubCommand() {
            super("setspawn", "Set spawn point at your current location (admin)");
            this.requirePermission("cris.spawn.setspawn");
        }

        @Override
        protected CompletableFuture<Void> execute(CommandContext ctx) {
            if (!(ctx.sender() instanceof Player player)) {
                ctx.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("command_only_players")));
                return CompletableFuture.completedFuture(null);
            }

            World world = player.getWorld();
            if (world == null) {
                ctx.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("you_are_not_in_world")));
                return CompletableFuture.completedFuture(null);
            }

            if (player.getTransformComponent() == null || player.getTransformComponent().getPosition() == null) {
                ctx.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("could_not_teleport", "No position")));
                return CompletableFuture.completedFuture(null);
            }

            double x = player.getTransformComponent().getPosition().getX();
            double y = player.getTransformComponent().getPosition().getY();
            double z = player.getTransformComponent().getPosition().getZ();
            float yaw = 0f;
            float pitch = 0f;
            if (player.getTransformComponent().getRotation() != null) {
                yaw = (float) player.getTransformComponent().getRotation().getX();
                pitch = (float) player.getTransformComponent().getRotation().getY();
            }

            SpawnStorage.SpawnData data = new SpawnStorage.SpawnData(world.getName(), x, y, z, yaw, pitch);
            spawnManager.setSpawn(data);
            ctx.sendMessage(MessageHelper.success(MessageConfig.getInstance().getMessage("spawn_set")));
            return CompletableFuture.completedFuture(null);
        }
    }
}
