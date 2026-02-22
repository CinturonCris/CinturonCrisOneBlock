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

public class DineroQuitarCommand extends AbstractAsyncCommand {

    private RequiredArg<PlayerRef> jugador;
    private RequiredArg<Integer> cantidad;

    public DineroQuitarCommand() {
        super("take", "Take money from a player (admin)");
        this.addAliases("quitar");
        this.setPermissionGroup(GameMode.Adventure);
        this.jugador = this.withRequiredArg("player", "Player name", ArgTypes.PLAYER_REF);
        this.cantidad = this.withRequiredArg("amount", "Amount to take", ArgTypes.INTEGER);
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
                    Integer amount = commandContext.get(this.cantidad);
                    
                    if (targetPlayerRef == null) {
                        player.sendMessage(MessageHelper.error("Player not found."));
                        return;
                    }
                    
                    if (amount == null || amount <= 0) {
                        player.sendMessage(MessageHelper.error("Amount must be greater than 0."));
                        return;
                    }
                    
                    Player targetPlayer = store.getComponent(targetPlayerRef.getReference(), Player.getComponentType());
                    if (targetPlayer == null) {
                        player.sendMessage(MessageHelper.error("Player is not in the world."));
                        return;
                    }

                    if (EconomyManager.getInstance().removeMoney(targetPlayerRef.getUuid(), amount.longValue())) {
                        player.sendMessage(MessageHelper.success("Removed $" + String.format("%,d", amount) + " from " + targetPlayer.getDisplayName() + "."));
                        targetPlayer.sendMessage(MessageHelper.withPrefix("$" + String.format("%,d", amount) + " was removed from you."));
                    } else {
                        player.sendMessage(MessageHelper.error("Player doesn't have enough money."));
                    }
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
