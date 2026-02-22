package org.CinturonCris.plugin.commands;

import org.CinturonCris.plugin.commands.subcommand.EcoGiveCommand;
import org.CinturonCris.plugin.commands.subcommand.EcoTakeCommand;
import org.CinturonCris.plugin.commands.subcommand.EcoResetCommand;
import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import java.util.concurrent.CompletableFuture;

public class EcoCommand extends AbstractAsyncCommand {

    public EcoCommand() {
        super("eco", "Economy commands (admin)");
        this.setPermissionGroup(GameMode.Adventure);
        
        // Agregar subcomandos con nombres en inglés
        this.addSubCommand(new EcoGiveCommand());
        this.addSubCommand(new EcoTakeCommand());
        this.addSubCommand(new EcoResetCommand());
    }

    @NonNullDecl
    @Override
    protected CompletableFuture<Void> executeAsync(com.hypixel.hytale.server.core.command.system.CommandContext commandContext) {
        commandContext.sendMessage(com.hypixel.hytale.server.core.Message.raw("Available commands:"));
        commandContext.sendMessage(com.hypixel.hytale.server.core.Message.raw("/eco give <player> <amount> - Give money to a player"));
        commandContext.sendMessage(com.hypixel.hytale.server.core.Message.raw("/eco take <player> <amount> - Take money from a player"));
        commandContext.sendMessage(com.hypixel.hytale.server.core.Message.raw("/eco reset <player> - Reset a player's balance to $0"));
        return CompletableFuture.completedFuture(null);
    }
}
