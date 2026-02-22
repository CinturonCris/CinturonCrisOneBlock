package org.CinturonCris.plugin.scoreboard;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.entity.entities.Player;
import java.util.Iterator;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public final class ScoreboardCommand extends AbstractCommand {
   private final NexusProteccionesScoreboardService service;
   private final NexusProteccionesScoreboardConfig config;
   private final RequiredArg<Integer> setIndexArg;
   private final RequiredArg<Integer> removeIndexArg;

   public ScoreboardCommand(final NexusProteccionesScoreboardService service, NexusProteccionesScoreboardConfig config) {
      super("scoreboard", "Edit CinturonCris Oneblock scoreboard (lines, title, logo, divider)");
      this.service = service;
      this.config = config;
      this.setAllowsExtraArguments(true);
      AbstractCommand reload = new AbstractCommand("reload", "Reload scoreboard config from file") {
         {
            Objects.requireNonNull(ScoreboardCommand.this);
         }

         protected CompletableFuture<Void> execute(CommandContext ctx) {
            return ScoreboardCommand.this.handleReload(ctx);
         }
      };
      this.addSubCommand(reload);
      AbstractCommand list = new AbstractCommand("list", "List scoreboard lines (1-12)") {
         {
            Objects.requireNonNull(ScoreboardCommand.this);
         }

         protected CompletableFuture<Void> execute(CommandContext ctx) {
            return ScoreboardCommand.this.handleList(ctx);
         }
      };
      this.addSubCommand(list);
      AbstractCommand set = new AbstractCommand("set", "Set a line by index") {
         {
            Objects.requireNonNull(ScoreboardCommand.this);
         }

         protected CompletableFuture<Void> execute(CommandContext ctx) {
            return ScoreboardCommand.this.handleSet(ctx);
         }
      };
      this.setIndexArg = set.withRequiredArg("index", "line index (1-12)", ArgTypes.INTEGER);
      set.setAllowsExtraArguments(true);
      this.addSubCommand(set);
      AbstractCommand add = new AbstractCommand("add", "Add a line") {
         {
            Objects.requireNonNull(ScoreboardCommand.this);
         }

         protected CompletableFuture<Void> execute(CommandContext ctx) {
            return ScoreboardCommand.this.handleAdd(ctx);
         }
      };
      add.setAllowsExtraArguments(true);
      this.addSubCommand(add);
      AbstractCommand remove = new AbstractCommand("remove", "Remove a line by index") {
         {
            Objects.requireNonNull(ScoreboardCommand.this);
         }

         protected CompletableFuture<Void> execute(CommandContext ctx) {
            return ScoreboardCommand.this.handleRemove(ctx);
         }
      };
      this.removeIndexArg = remove.withRequiredArg("index", "line index (1-12)", ArgTypes.INTEGER);
      this.addSubCommand(remove);
      AbstractCommand save = new AbstractCommand("save", "Save lines and settings to config.yaml") {
         {
            Objects.requireNonNull(ScoreboardCommand.this);
         }

         protected CompletableFuture<Void> execute(CommandContext ctx) {
            return ScoreboardCommand.this.handleSave(ctx);
         }
      };
      this.addSubCommand(save);
      AbstractCommand show = new AbstractCommand("show", "Show scoreboard HUD") {
         protected CompletableFuture<Void> execute(CommandContext ctx) {
            if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.coreboard.show")) {
               Player player = (Player)ctx.senderAs(Player.class);
               service.showHud(player);
               ctx.sendMessage(service.text("Scoreboard visible."));
               return CompletableFuture.<Void>completedFuture(null);
            } else {
               ctx.sendMessage(service.text("[CinturonCrisOneblock] Missing permission: cris.coreboard.show"));
               return CompletableFuture.<Void>completedFuture(null);
            }
         }
      };
      this.addSubCommand(show);
      AbstractCommand off = new AbstractCommand("off", "Hide scoreboard HUD") {
         protected CompletableFuture<Void> execute(CommandContext ctx) {
            if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.coreboard.off")) {
               Player player = (Player)ctx.senderAs(Player.class);
               service.hideHud(player);
               ctx.sendMessage(service.text("Scoreboard hidden."));
               return CompletableFuture.<Void>completedFuture(null);
            } else {
               ctx.sendMessage(service.text("[CinturonCrisOneblock] Missing permission: cris.coreboard.off"));
               return CompletableFuture.<Void>completedFuture(null);
            }
         }
      };
      this.addSubCommand(off);
      AbstractCommand divider = new AbstractCommand("divider", "Toggle divider visibility [on|off|toggle]") {
         {
            Objects.requireNonNull(ScoreboardCommand.this);
         }

         protected CompletableFuture<Void> execute(CommandContext ctx) {
            return ScoreboardCommand.this.handleDivider(ctx);
         }
      };
      divider.setAllowsExtraArguments(true);
      divider.requirePermission("cris.scoreboard.divider");
      this.addSubCommand(divider);
      AbstractCommand help = new AbstractCommand("help", "Show scoreboard command help") {
         {
            Objects.requireNonNull(ScoreboardCommand.this);
         }

         protected CompletableFuture<Void> execute(CommandContext ctx) {
            return ScoreboardCommand.this.handleHelp(ctx);
         }
      };
      this.addSubCommand(help);
   }

   protected CompletableFuture<Void> execute(CommandContext ctx) {
      if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.scoreboard.editor")) {
         Player player = (Player)ctx.senderAs(Player.class);
         if (player != null) {
            this.service.openEditor(player);
            return CompletableFuture.<Void>completedFuture(null);
         } else {
            return this.handleList(ctx);
         }
      } else {
         ctx.sendMessage(this.service.text("Missing permission: cris.scoreboard.editor"));
         return CompletableFuture.<Void>completedFuture(null);
      }
   }

   private CompletableFuture<Void> handleReload(CommandContext ctx) {
      if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.scoreboard.reload")) {
         this.service.reloadConfig();
         ctx.sendMessage(this.service.text("Configuration reloaded."));
         return CompletableFuture.<Void>completedFuture(null);
      } else {
         ctx.sendMessage(this.service.text("Missing permission: cris.scoreboard.reload"));
         return CompletableFuture.<Void>completedFuture(null);
      }
   }

   private CompletableFuture<Void> handleList(CommandContext ctx) {
      if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.scoreboard.list")) {
         StringBuilder sb = new StringBuilder("Lines (" + this.service.lines().size() + "):");
         int i = 1;

         for(Iterator var4 = this.service.lines().iterator(); var4.hasNext(); ++i) {
            String line = (String)var4.next();
            sb.append("\n").append(i).append(": ").append(line == null ? "" : line);
         }

         ctx.sendMessage(this.service.text(sb.toString()));
         return CompletableFuture.<Void>completedFuture(null);
      } else {
         ctx.sendMessage(this.service.text("Missing permission: cris.scoreboard.list"));
         return CompletableFuture.<Void>completedFuture(null);
      }
   }

   private CompletableFuture<Void> handleSet(CommandContext ctx) {
      if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.scoreboard.set")) {
         Integer idx = (Integer)ctx.get(this.setIndexArg);
         if (idx != null && idx >= 1 && idx <= 12) {
            String value = this.parseTextAfter(ctx.getInputString(), 3);
            if (value.isEmpty()) {
               ctx.sendMessage(this.service.text("Usage: /scoreboard set <index> <text>"));
               return CompletableFuture.<Void>completedFuture(null);
            } else {
               this.service.setLine(idx - 1, value);
               ctx.sendMessage(this.service.text("Set line " + idx + " to: " + value));
               return CompletableFuture.<Void>completedFuture(null);
            }
         } else {
            ctx.sendMessage(this.service.text("Index must be between 1 and 12"));
            return CompletableFuture.<Void>completedFuture(null);
         }
      } else {
         ctx.sendMessage(this.service.text("Missing permission: cris.scoreboard.set"));
         return CompletableFuture.<Void>completedFuture(null);
      }
   }

   private CompletableFuture<Void> handleAdd(CommandContext ctx) {
      if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.scoreboard.add")) {
         String value = this.parseTextAfter(ctx.getInputString(), 2);
         if (value.isEmpty()) {
            ctx.sendMessage(this.service.text("Usage: /scoreboard add <text>"));
            return CompletableFuture.<Void>completedFuture(null);
         } else {
            boolean ok = this.service.addLine(value);
            if (!ok) {
               ctx.sendMessage(this.service.text("Cannot add more than 12 lines."));
               return CompletableFuture.<Void>completedFuture(null);
            } else {
               ctx.sendMessage(this.service.text("Line added: " + value));
               return CompletableFuture.<Void>completedFuture(null);
            }
         }
      } else {
            ctx.sendMessage(this.service.text("Missing permission: cris.scoreboard.add"));
         return CompletableFuture.<Void>completedFuture(null);
      }
   }

   private CompletableFuture<Void> handleRemove(CommandContext ctx) {
      if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.scoreboard.remove")) {
         Integer idx = (Integer)ctx.get(this.removeIndexArg);
         if (idx != null && idx >= 1 && idx <= 12) {
            boolean ok = this.service.removeLine(idx - 1);
            if (!ok) {
               ctx.sendMessage(this.service.text("No line at index " + idx));
               return CompletableFuture.<Void>completedFuture(null);
            } else {
               ctx.sendMessage(this.service.text("Line removed: " + idx));
               return CompletableFuture.<Void>completedFuture(null);
            }
         } else {
            ctx.sendMessage(this.service.text("Index must be between 1 and 12"));
            return CompletableFuture.<Void>completedFuture(null);
         }
      } else {
         ctx.sendMessage(this.service.text("Missing permission: cris.scoreboard.remove"));
         return CompletableFuture.<Void>completedFuture(null);
      }
   }

   private CompletableFuture<Void> handleSave(CommandContext ctx) {
      if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.scoreboard.save")) {
         this.service.saveConfig();
         ctx.sendMessage(this.service.text("Scoreboard lines and settings saved to config.yaml."));
         return CompletableFuture.<Void>completedFuture(null);
      } else {
         ctx.sendMessage(this.service.text("Missing permission: cris.scoreboard.save"));
         return CompletableFuture.<Void>completedFuture(null);
      }
   }

   private CompletableFuture<Void> handleDivider(CommandContext ctx) {
      if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.scoreboard.divider")) {
         String targetArg = this.parseTextAfter(ctx.getInputString(), 2).trim();
         boolean current = this.service.dividerVisible();
         boolean target;
         if (targetArg.isEmpty()) {
            target = !current;
         } else if (!targetArg.equalsIgnoreCase("on") && !targetArg.equalsIgnoreCase("show")) {
            if (!targetArg.equalsIgnoreCase("off") && !targetArg.equalsIgnoreCase("hide")) {
               if (!targetArg.equalsIgnoreCase("toggle")) {
                  ctx.sendMessage(this.service.text("Usage: /scoreboard divider [on|off|toggle]"));
                  return CompletableFuture.<Void>completedFuture(null);
               }

               target = !current;
            } else {
               target = false;
            }
         } else {
            target = true;
         }

         boolean changed = this.service.setDividerVisible(target, true);
         String state = target ? "visible" : "hidden";
         ctx.sendMessage(this.service.text(changed ? "Divider is now " + state + "." : "Divider is already " + state + "."));
         return CompletableFuture.<Void>completedFuture(null);
      } else {
         ctx.sendMessage(this.service.text("Missing permission: cris.scoreboard.divider"));
         return CompletableFuture.<Void>completedFuture(null);
      }
   }

   private CompletableFuture<Void> handleHelp(CommandContext ctx) {
      if (ctx.isPlayer() && ((Player)ctx.senderAs(Player.class)).hasPermission("cris.scoreboard.help")) {
         String help = String.join("\n", "/scoreboard (open panel editor)", "/scoreboard reload", "/scoreboard list", "/scoreboard set <index> <text>", "/scoreboard add <text>", "  tip: wrap text in quotes to keep spaces, e.g. /scoreboard add \"    centered text    \"", "/scoreboard remove <index>", "/scoreboard save", "/scoreboard divider [on|off|toggle]", "/scoreboard show", "/scoreboard off", "/scoreboard help", "Placeholders: " + this.service.placeholdersLine());
         ctx.sendMessage(this.service.text(help));
         return CompletableFuture.<Void>completedFuture(null);
      } else {
         ctx.sendMessage(this.service.text("Missing permission: cris.scoreboard.help"));
         return CompletableFuture.<Void>completedFuture(null);
      }
   }

   private String parseTextAfter(String input, int skipTokens) {
      if (input != null && !input.isEmpty()) {
         String[] tokens = input.split(" ");
         if (tokens.length <= skipTokens) {
            return "";
         } else {
            StringBuilder sb = new StringBuilder();

            for(int i = skipTokens; i < tokens.length; ++i) {
               if (i > skipTokens) {
                  sb.append(" ");
               }

               sb.append(tokens[i]);
            }

            String raw = sb.toString().trim();
            if (raw.startsWith("\"") && raw.endsWith("\"") && raw.length() >= 2) {
               raw = raw.substring(1, raw.length() - 1);
            }

            return raw;
         }
      } else {
         return "";
      }
   }
}
