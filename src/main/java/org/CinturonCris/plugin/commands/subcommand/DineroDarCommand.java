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

public class DineroDarCommand extends AbstractAsyncCommand {

    private RequiredArg<PlayerRef> jugador;
    private RequiredArg<Integer> cantidad;

    public DineroDarCommand() {
        super("give", "Give money to a player");
        this.addAliases("dar");
        this.setPermissionGroup(GameMode.Adventure);
        this.jugador = this.withRequiredArg("player", "Player name", ArgTypes.PLAYER_REF);
        this.cantidad = this.withRequiredArg("amount", "Amount to give", ArgTypes.INTEGER);
    }

    @NonNullDecl
    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext commandContext) {
        CommandSender sender = commandContext.sender();
        if (sender instanceof Player player) {
            Ref<EntityStore> ref = player.getReference();
            if (ref != null && ref.isValid()) {
                Store<EntityStore> store = ref.getStore();
                World world = store.getExternalData().getWorld();
                return CompletableFuture.runAsync(() -> {
                    PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
                    if (playerRef == null) {
                        player.sendMessage(MessageHelper.error("Error getting your information."));
                        return;
                    }
                    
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
                    
                    // No permitir darse dinero a sí mismo
                    if (playerRef.getUuid().equals(targetPlayerRef.getUuid())) {
                        player.sendMessage(MessageHelper.error("You cannot give money to yourself."));
                        return;
                    }
                    
                    Player targetPlayer = store.getComponent(targetPlayerRef.getReference(), Player.getComponentType());
                    if (targetPlayer == null) {
                        player.sendMessage(MessageHelper.error("Player is not in the world."));
                        return;
                    }

                    EconomyManager economyManager = EconomyManager.getInstance();
                    long senderBalance = economyManager.getBalance(playerRef.getUuid());
                    long amountToGive = amount.longValue();
                    
                    // Verificar que el jugador tenga suficiente dinero
                    if (senderBalance < amountToGive) {
                        player.sendMessage(MessageHelper.error("You don't have enough money. You have: $" + String.format("%,d", senderBalance) + ", you need: $" + String.format("%,d", amountToGive)));
                        return;
                    }
                    
                    // Restar dinero del que da y sumar al que recibe
                    if (!economyManager.removeMoney(playerRef.getUuid(), amountToGive)) {
                        player.sendMessage(MessageHelper.error("Error processing the transaction."));
                        return;
                    }
                    
                    economyManager.addMoney(targetPlayerRef.getUuid(), amountToGive);
                    
                    player.sendMessage(MessageHelper.success("You gave $" + String.format("%,d", amountToGive) + " to " + targetPlayer.getDisplayName() + "."));
                    targetPlayer.sendMessage(MessageHelper.withPrefix("You received $" + String.format("%,d", amountToGive) + " from " + player.getDisplayName() + "."));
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
