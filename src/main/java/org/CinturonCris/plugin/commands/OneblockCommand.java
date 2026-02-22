package org.CinturonCris.plugin.commands;

import org.CinturonCris.plugin.oneblock.OneblockManager;
import org.CinturonCris.plugin.oneblock.OneblockStorage;
import org.CinturonCris.plugin.util.MessageConfig;
import org.CinturonCris.plugin.util.MessageHelper;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import java.util.concurrent.CompletableFuture;

/**
 * /is or /ob: teleport to your oneblock island (single block, expandable up to 100x100).
 */
public class OneblockCommand extends AbstractAsyncCommand {

    public OneblockCommand() {
        super("is", "Teleport to your oneblock island");
        this.addAliases("ob", "island", "oneblock");
        this.setPermissionGroup(GameMode.Adventure);
    }

    @NonNullDecl
    @Override
    protected CompletableFuture<Void> executeAsync(com.hypixel.hytale.server.core.command.system.CommandContext commandContext) {
        com.hypixel.hytale.server.core.command.system.CommandSender sender = commandContext.sender();
        if (!(sender instanceof Player player)) {
            commandContext.sendMessage(MessageHelper.withPrefix(MessageConfig.getInstance().getMessage("command_only_players")));
            return CompletableFuture.completedFuture(null);
        }

        World world = OneblockManager.getOneblockWorld();
        if (world == null) {
            String msg = MessageConfig.getInstance().getMessage("world_not_loaded", OneblockManager.ONEBLOCK_WORLD_NAME, OneblockManager.ONEBLOCK_WORLD_NAME);
            commandContext.sendMessage(MessageHelper.error(msg));
            return CompletableFuture.completedFuture(null);
        }

        final World targetWorld = world;
        final Player playerFinal = player;
        World playerWorld = player.getWorld();
        if (playerWorld == null) playerWorld = targetWorld;
        final World runOnWorld = playerWorld;
        CompletableFuture<Void> future = new CompletableFuture<>();
        runOnWorld.execute(() -> {
            try {
                Ref<EntityStore> ref = playerFinal.getReference();
                if (ref == null || !ref.isValid()) {
                    playerFinal.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("you_are_not_in_world")));
                    future.complete(null);
                    return;
                }
                Store<EntityStore> store = ref.getStore();
                PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
                if (playerRef == null) {
                    playerFinal.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("could_not_get_player_ref")));
                    future.complete(null);
                    return;
                }
                OneblockManager manager = OneblockManager.getInstance();
                OneblockStorage.IslandEntry island = manager.getOrCreateIsland(playerRef.getUuid());
                double spawnX = island.baseX + 0.5;
                double spawnY = OneblockManager.OB_Y + 1.0;
                double spawnZ = island.baseZ + 0.5;
                Vector3d position = new Vector3d(spawnX, spawnY, spawnZ);
                Vector3f rotation = new Vector3f(0f, 0f, 0f);

                store.putComponent(
                        ref,
                        Teleport.getComponentType(),
                        new Teleport(targetWorld, position, rotation)
                );
                if (!island.initialBlockPlaced) {
                    String firstBlock = manager.getBlockForTier(island.breakCount);
                    manager.scheduleRegenerate(targetWorld, island.baseX, OneblockManager.OB_Y, island.baseZ, firstBlock);
                    manager.markInitialBlockPlaced(playerRef.getUuid());
                }
                playerFinal.sendMessage(MessageHelper.success(MessageConfig.getInstance().getMessage("teleported_to_island")));
                future.complete(null);
            } catch (Exception e) {
                String err = e.getMessage() != null ? e.getMessage() : "unknown error";
                playerFinal.sendMessage(MessageHelper.error(MessageConfig.getInstance().getMessage("could_not_teleport", err)));
                future.completeExceptionally(e);
            }
        });
        return future;
    }
}
