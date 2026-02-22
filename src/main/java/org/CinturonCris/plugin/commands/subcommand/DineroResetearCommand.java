package org.CinturonCris.plugin.commands.subcommand;

import org.CinturonCris.plugin.economy.EconomyManager;
import org.CinturonCris.plugin.util.MessageHelper;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class DineroResetearCommand extends AbstractAsyncCommand {

    private RequiredArg<PlayerRef> jugador;

    public DineroResetearCommand() {
        super("reset", "Reset a player's balance to $0 (admin)");
        this.addAliases("resetear");
        this.setPermissionGroup(GameMode.Adventure);
        this.jugador = this.withRequiredArg("player", "Player name", ArgTypes.PLAYER_REF);
    }

    @NonNullDecl
    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext commandContext) {
        CommandSender sender = commandContext.sender();
        if (sender instanceof Player player) {
            // Verificar que el jugador esté en modo creativo (admin)
            if (player.getGameMode() != GameMode.Creative) {
                player.sendMessage(MessageHelper.error("Only creative mode administrators can use this command."));
                return CompletableFuture.completedFuture(null);
            }
            
            Ref<EntityStore> ref = player.getReference();
            if (ref != null && ref.isValid()) {
                Store<EntityStore> store = ref.getStore();
                World world = store.getExternalData().getWorld();
                return CompletableFuture.runAsync(() -> {
                    PlayerRef targetPlayerRef = commandContext.get(this.jugador);
                    
                    if (targetPlayerRef == null) {
                        player.sendMessage(MessageHelper.error("Player not found."));
                        return;
                    }
                    
                    Player targetPlayer = store.getComponent(targetPlayerRef.getReference(), Player.getComponentType());
                    if (targetPlayer == null) {
                        player.sendMessage(MessageHelper.error("Player is not in the world."));
                        return;
                    }

                    EconomyManager.getInstance().resetBalance(targetPlayerRef.getUuid());
                    player.sendMessage(MessageHelper.success("Reset " + targetPlayer.getDisplayName() + "'s balance to $0."));
                    targetPlayer.sendMessage(MessageHelper.withPrefix("Your balance has been reset to $0."));
                }, world);
            } else {
                commandContext.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
                return CompletableFuture.completedFuture(null);
            }
        } else {
            return CompletableFuture.completedFuture(null);
        }
    }
}
