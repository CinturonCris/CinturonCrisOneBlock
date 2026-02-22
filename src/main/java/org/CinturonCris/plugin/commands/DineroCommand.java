package org.CinturonCris.plugin.commands;

import org.CinturonCris.plugin.commands.subcommand.DineroDarCommand;
import org.CinturonCris.plugin.commands.subcommand.DineroQuitarCommand;
import org.CinturonCris.plugin.commands.subcommand.DineroResetearCommand;
import org.CinturonCris.plugin.ui.ComercioPage;
import org.CinturonCris.plugin.util.MessageHelper;
import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import java.util.concurrent.CompletableFuture;

public class DineroCommand extends AbstractAsyncCommand {

    public DineroCommand() {
        super("money", "Money commands");
        this.addAliases("dinero");
        this.setPermissionGroup(GameMode.Adventure);
        
        this.addSubCommand(new DineroDarCommand());
        this.addSubCommand(new DineroQuitarCommand());
        this.addSubCommand(new DineroResetearCommand());
    }

    @NonNullDecl
    @Override
    protected CompletableFuture<Void> executeAsync(@NonNullDecl com.hypixel.hytale.server.core.command.system.CommandContext commandContext) {
        com.hypixel.hytale.server.core.command.system.CommandSender sender = commandContext.sender();
        
        if (sender instanceof Player player) {
            com.hypixel.hytale.component.Ref<com.hypixel.hytale.server.core.universe.world.storage.EntityStore> ref = player.getReference();
            if (ref != null && ref.isValid()) {
                com.hypixel.hytale.component.Store<com.hypixel.hytale.server.core.universe.world.storage.EntityStore> store = ref.getStore();
                com.hypixel.hytale.server.core.universe.world.World world = store.getExternalData().getWorld();
                
                return CompletableFuture.runAsync(() -> {
                    PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
                    if (playerRef != null) {
                        long balance = ComercioPage.getBalanceForPlayer(player);
                        String balanceText = formatMoney(balance);
                        player.sendMessage(MessageHelper.withPrefix("Your money: " + balanceText));
                    }
                }, world);
            } else {
                commandContext.sendMessage(com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
                return CompletableFuture.completedFuture(null);
            }
        }
        
        commandContext.sendMessage(MessageHelper.withPrefix("This command can only be used by players."));
        return CompletableFuture.completedFuture(null);
    }
    
    private String formatMoney(long amount) {
        try {
            return "$" + String.format("%,d", amount);
        } catch (Exception e) {
            return "$" + String.valueOf(amount);
        }
    }
}
