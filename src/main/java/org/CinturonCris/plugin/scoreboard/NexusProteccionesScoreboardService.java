package org.CinturonCris.plugin.scoreboard;

import com.buuz135.mhud.MultipleHUD;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.PageManager;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.server.core.util.BsonUtil;
import com.hypixel.hytale.logger.HytaleLogger;
import org.CinturonCris.plugin.economy.EconomyManager;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

public final class NexusProteccionesScoreboardService {
   private static final String PLACEHOLDERS = "{server}, {world}, {online}, {max_players}, {player}, {playtime}, {tps}, {balance}, {money}, {pos_x}, {pos_y}, {pos_z}, {gamemode}, {world_tick}, {chunk_x}, {chunk_z}, {uuid}";
   private static final int DEFAULT_OFFSET_RIGHT = 1;
   private static final int DEFAULT_OFFSET_TOP = 300;
   private static final long REFRESH_INTERVAL_MS = 1000L;
   private final Map<UUID, NexusProteccionesScoreboardService.TrackedHud> huds = new ConcurrentHashMap();
   private final ScheduledExecutorService refresher;
   private NexusProteccionesScoreboardConfig config;
   private final String serverName;
   private final int configuredMaxPlayers;
   private final List<String> mutableLines;
   private final NexusProteccionesScoreboardService.EconomyBalanceSource economyBalanceSource;
   private PlaytimeStorage playtimeStorage;
   private final Path playtimeStoragePath;
   private final HytaleLogger logger = HytaleLogger.getLogger().getSubLogger("CinturonCrisOneblock");
   private boolean playtimeDirty = false;
   private final Map<UUID, Long> lastSavedPlaytime = new ConcurrentHashMap<>();

   public NexusProteccionesScoreboardService(NexusProteccionesScoreboardConfig config) {
      this.config = config;
      this.mutableLines = new ArrayList(config.lines());
      this.economyBalanceSource = new NexusProteccionesScoreboardService.EconomyBalanceSource();
      ThreadFactory factory = (runnable) -> {
         Thread t = new Thread(runnable, "NexusProtecciones-Refresher");
         t.setDaemon(true);
         return t;
      };
      this.refresher = Executors.newSingleThreadScheduledExecutor(factory);
      String resolvedName = "Server";
      int resolvedMaxPlayers = 0;

      try {
         if (HytaleServer.get().getConfig() != null) {
            if (HytaleServer.get().getConfig().getServerName() != null) {
               resolvedName = HytaleServer.get().getConfig().getServerName();
            }

            resolvedMaxPlayers = HytaleServer.get().getConfig().getMaxPlayers();
         }
      } catch (Throwable var6) {
      }

      this.serverName = resolvedName;
      this.configuredMaxPlayers = resolvedMaxPlayers;
      
      this.playtimeStoragePath = config.dataDir().resolve("playtime.json");
      this.loadPlaytimeStorage();
   }

   public void start() {
      this.refresher.scheduleAtFixedRate(this::refreshAll, 1000L, 1000L, TimeUnit.MILLISECONDS);
      this.refresher.scheduleAtFixedRate(this::savePlaytimeIfDirty, 30L, 30L, TimeUnit.SECONDS);
   }

   public void stop() {
      Iterator var1 = this.huds.values().iterator();

      while(var1.hasNext()) {
            NexusProteccionesScoreboardService.TrackedHud tracked = (NexusProteccionesScoreboardService.TrackedHud)var1.next();
         if (tracked != null && tracked.player != null && tracked.ref != null) {
            UUID playerUUID = tracked.ref.getUuid();
            if (playerUUID != null) {
               this.savePlayerPlaytime(playerUUID, tracked.joinedAtMs);
            }
            MultipleHUD.getInstance().hideCustomHud(tracked.player, tracked.ref, "CinturonCrisOneblock");
         }
      }

      this.savePlaytimeIfDirty();
      
      this.huds.clear();
      this.refresher.shutdownNow();
   }

   public void handlePlayerConnect(PlayerConnectEvent event) {
      PlayerRef playerRef = event.getPlayerRef();
      if (playerRef != null) {
         UUID playerUUID = playerRef.getUuid();
         if (playerUUID != null) {
            this.loadPlayerPlaytime(playerUUID);
         }
      }
   }

   public void handlePlayerReady(PlayerReadyEvent event) {
      Player player = event.getPlayer();
      if (player != null) {
         this.ensureLines();
         PlayerRef ref = player.getPlayerRef();
         if (ref != null) {
            UUID id = ref.getUuid();
            if (id != null) {
               if (this.huds.containsKey(id)) {
                  this.refresher.execute(() -> {
                     this.refreshSingle(id);
                  });
               } else {
                  this.refresher.schedule(() -> {
                     this.openHud(player, ref);
                  }, 500L, TimeUnit.MILLISECONDS);
               }
            }
         }
      }
   }

   public void openEditor(Player player) {
      if (player != null) {
         this.ensureLines();
         PlayerRef ref = player.getPlayerRef();
         if (ref != null && ref.getUuid() != null && ref.getReference() != null && ref.getReference().getStore() != null) {
            PageManager pageManager = player.getPageManager();
            if (pageManager != null) {
               ScoreboardEditorPage page = new ScoreboardEditorPage(ref, this, this.config, new ArrayList(this.mutableLines));
               pageManager.openCustomPage(ref.getReference(), ref.getReference().getStore(), page);
            }
         }
      }
   }

   public void handlePlayerDisconnect(PlayerDisconnectEvent event) {
      PlayerRef ref = event.getPlayerRef();
      if (ref != null && ref.getUuid() != null) {
         UUID id = ref.getUuid();
         NexusProteccionesScoreboardService.TrackedHud tracked = (NexusProteccionesScoreboardService.TrackedHud)this.huds.remove(id);
         if (tracked != null) {
            this.savePlayerPlaytime(id, tracked.joinedAtMs);
            MultipleHUD.getInstance().hideCustomHud(tracked.player, ref, "CinturonCrisOneblock");
            PrintStream var10000 = System.out;
            String var10001 = this.safePlayerName(tracked.player);
            var10000.println("[Oneblock] HUD removed for " + var10001);
         }

      }
   }

   public void showHud(Player player) {
      if (player != null && player.getPlayerRef() != null) {
         this.openHud(player, player.getPlayerRef());
      }
   }

   public void hideHud(Player player) {
      if (player != null && player.getPlayerRef() != null && player.getPlayerRef().getUuid() != null) {
         UUID id = player.getPlayerRef().getUuid();
         NexusProteccionesScoreboardService.TrackedHud tracked = (NexusProteccionesScoreboardService.TrackedHud)this.huds.get(id);
         if (tracked != null && tracked.hud != null) {
            this.executeOnWorldThread(player, () -> {
               tracked.hud.hideHud();
            });
            this.huds.remove(id);
            PrintStream var10000 = System.out;
            String var10001 = this.safePlayerName(player);
            var10000.println("[Oneblock] HUD hidden for " + var10001);
         }

      }
   }

   private void openHud(Player player, PlayerRef ref) {
      if (player != null && ref != null && ref.getUuid() != null) {
         UUID id = ref.getUuid();
         if (this.huds.containsKey(id)) {
            this.refreshSingle(id);
         } else {
            // Cargar tiempo de juego guardado al conectar
            this.loadPlayerPlaytime(id);
            
            NexusProteccionesScoreboardHud hud = new NexusProteccionesScoreboardHud(ref, this.config);
            ScoreboardView view = this.buildView(player, this.huds.size() + 1);
            hud.refresh(player, ref, view);
            MultipleHUD.getInstance().setCustomHud(player, ref, "CinturonCrisOneblock", hud);
            this.huds.put(id, new NexusProteccionesScoreboardService.TrackedHud(player, ref, hud));
            this.refreshSingle(id);
            PrintStream var10000 = System.out;
            String var10001 = this.safePlayerName(player);
            var10000.println("[Oneblock] HUD shown for " + var10001);
         }
      }
   }

   private void scheduleRearm(UUID id, long delayMs) {
      this.refresher.schedule(() -> {
         this.refreshSingle(id);
      }, delayMs, TimeUnit.MILLISECONDS);
   }

   private void refreshAll() {
      Iterator var1 = this.huds.entrySet().iterator();

      while(true) {
         while(var1.hasNext()) {
            Entry<UUID, NexusProteccionesScoreboardService.TrackedHud> entry = (Entry)var1.next();
            UUID id = (UUID)entry.getKey();
            NexusProteccionesScoreboardService.TrackedHud tracked = (NexusProteccionesScoreboardService.TrackedHud)entry.getValue();
            if (tracked == null) {
               this.huds.remove(id);
            } else {
               Player player = tracked.player;
               if (player != null && !player.wasRemoved()) {
                  PlayerRef ref = tracked.ref;
                  NexusProteccionesScoreboardHud hud = tracked.hud;
                  this.executeOnWorldThread(player, () -> {
                     try {
                        hud.refresh(player, ref, this.buildView(player, this.huds.size()));
                     } catch (Throwable var5) {
                     }

                  });
               } else {
                  this.huds.remove(id);
               }
            }
         }

         return;
      }
   }

   private void refreshSingle(UUID id) {
      NexusProteccionesScoreboardService.TrackedHud tracked = (NexusProteccionesScoreboardService.TrackedHud)this.huds.get(id);
      if (tracked != null) {
         Player player = tracked.player;
         if (player != null && !player.wasRemoved()) {
            PlayerRef ref = tracked.ref;
            NexusProteccionesScoreboardHud hud = tracked.hud;
            this.executeOnWorldThread(player, () -> {
               try {
                  hud.refresh(player, ref, this.buildView(player, this.huds.size()));
               } catch (Throwable var5) {
               }

            });
         } else {
            this.huds.remove(id);
         }
      }
   }

   private void executeOnWorldThread(Player player, Runnable action) {
      if (player != null && action != null) {
         World world = player.getWorld();
         if (world != null) {
            world.execute(action);
         }
      }
   }

   private ScoreboardView buildView(Player player, int onlineCount) {
      List<ScoreboardView.LineRender> formatted = this.formatLines(player, onlineCount);
      NexusProteccionesScoreboardService.LineParts titleParts = this.decodeLine(this.config.title());
      return new ScoreboardView(
          titleParts.text(),
          titleParts.color(),
          this.config.offsetRight(),
          this.config.offsetTop(),
          List.copyOf(formatted),
          this.config.showDivider()
      );
   }

   private List<ScoreboardView.LineRender> formatLines(Player player, int onlineCount) {
      List<ScoreboardView.LineRender> formatted = new ArrayList();
      if (this.mutableLines.isEmpty()) {
         return formatted;
      } else {
         int max = Math.min(this.config.maxLines(), 12);
         Iterator var5 = this.mutableLines.iterator();

         while(var5.hasNext()) {
            String template = (String)var5.next();
            if (template != null) {
               String lineWithPlaceholders = this.applyPlaceholders(template, player, onlineCount);
               NexusProteccionesScoreboardService.BoldResult boldResult = this.stripBoldMarkers(lineWithPlaceholders);
               List<ScoreboardView.LineSegment> segments = this.parseSegments(boldResult.text());
               formatted.add(new ScoreboardView.LineRender(List.copyOf(segments), boldResult.bold()));
               if (formatted.size() >= max) {
                  break;
               }
            }
         }

         return formatted;
      }
   }

   private String applyPlaceholders(String template, Player player, int onlineCount) {
      String result = template.replace("{server}", this.serverName);
      result = result.replace("{player}", this.safePlayerName(player));
      result = result.replace("{world}", this.safeWorld(player));
      result = result.replace("{online}", Integer.toString(Math.max(onlineCount, 0)));
      result = result.replace("{max_players}", Integer.toString(this.resolveMaxPlayers(onlineCount)));
      result = result.replace("{playtime}", this.formatPlaytime(player));
      result = result.replace("{tps}", this.formatTps(player));
      String balanceValue = this.formatBalance(player);
      result = result.replace("{money}", balanceValue);
      result = result.replace("{balance}", balanceValue);
      result = result.replace("{pos_x}", this.formatPos(player, NexusProteccionesScoreboardService.Axis.X));
      result = result.replace("{pos_y}", this.formatPos(player, NexusProteccionesScoreboardService.Axis.Y));
      result = result.replace("{pos_z}", this.formatPos(player, NexusProteccionesScoreboardService.Axis.Z));
      result = result.replace("{gamemode}", this.formatGameMode(player));
      result = result.replace("{world_tick}", this.formatWorldTick(player));
      result = result.replace("{chunk_x}", this.formatChunk(player, NexusProteccionesScoreboardService.Axis.X));
      result = result.replace("{chunk_z}", this.formatChunk(player, NexusProteccionesScoreboardService.Axis.Z));
      result = result.replace("{uuid}", this.formatUuid(player));
      return result;
   }

   private int resolveMaxPlayers(int onlineCount) {
      if (this.configuredMaxPlayers > 0) {
         return this.configuredMaxPlayers;
      } else {
         try {
            if (HytaleServer.get().getConfig() != null) {
               int maxPlayers = HytaleServer.get().getConfig().getMaxPlayers();
               if (maxPlayers > 0) {
                  return maxPlayers;
               }
            }
         } catch (Throwable var3) {
         }

         return Math.max(onlineCount, 1);
      }
   }

   public List<String> lines() {
      return Collections.unmodifiableList(this.mutableLines);
   }

   public void setLine(int index, String text) {
      this.ensureSize(index + 1);
      this.mutableLines.set(index, text);
      this.refreshAll();
   }

   public boolean addLine(String text) {
      if (this.mutableLines.size() >= 12) {
         return false;
      } else {
         this.mutableLines.add(text);
         this.refreshAll();
         return true;
      }
   }

   public boolean removeLine(int index) {
      if (index >= 0 && index < this.mutableLines.size()) {
         this.mutableLines.remove(index);
         this.refreshAll();
         return true;
      } else {
         return false;
      }
   }

   public void saveConfig() {
      this.config = this.config.withLines(this.mutableLines);
      NexusProteccionesScoreboardConfig.persist(this.config);
      this.refreshAll();
   }

   public void reloadConfig() {
      this.config = NexusProteccionesScoreboardConfig.load(this.config.dataDir());
      this.mutableLines.clear();
      this.mutableLines.addAll(this.config.lines());
      this.refreshAll();
   }

   public void applyEditorUpdate(String requestedTitle, List<String> requestedLines, int offsetRight, int offsetTop, boolean persist) {
      List<String> sanitized = this.sanitizeLines(requestedLines);
      if (((List)sanitized).isEmpty()) {
         sanitized = new ArrayList(this.mutableLines.isEmpty() ? this.config.lines() : this.mutableLines);
      }

      this.mutableLines.clear();
      this.mutableLines.addAll((Collection)sanitized);
      String title = this.sanitizeTitle(requestedTitle);
      this.config = this.config.withTitleAndLines(title, this.mutableLines);
      if (persist) {
         NexusProteccionesScoreboardConfig.persist(this.config);
      }

      this.refreshAll();
   }

   public boolean dividerVisible() {
      return this.config.showDivider();
   }

   public boolean setDividerVisible(boolean visible, boolean persist) {
      if (this.config.showDivider() == visible) {
         return false;
      } else {
         this.config = this.config.withDividerVisible(visible);
         if (persist) {
            NexusProteccionesScoreboardConfig.persist(this.config);
         }

         this.refreshAll();
         return true;
      }
   }

   public String placeholdersLine() {
      return "{server}, {world}, {online}, {max_players}, {player}, {playtime}, {tps}, {balance}, {money}, {pos_x}, {pos_y}, {pos_z}, {gamemode}, {world_tick}, {chunk_x}, {chunk_z}, {uuid}";
   }

   private void ensureSize(int size) {
      while(this.mutableLines.size() < size) {
         this.mutableLines.add("");
      }

   }

   private void ensureLines() {
      if (this.mutableLines.isEmpty()) {
         this.mutableLines.addAll(this.config.lines());
      }

   }

   Message text(String raw) {
      return Message.raw(raw);
   }

   private String formatPlaytime(Player player) {
      if (player == null) {
         return "00h 00m 00s";
      }
      
      PlayerRef ref = player.getPlayerRef();
      if (ref == null) {
         return "00h 00m 00s";
      }
      
      UUID playerUUID = ref.getUuid();
      if (playerUUID == null) {
         return "00h 00m 00s";
      }
      
      // Asegurar que playtimeStorage esté inicializado
      if (this.playtimeStorage == null) {
         this.loadPlaytimeStorage();
      }
      
      // Obtener tiempo total guardado
      long savedPlaytime = this.playtimeStorage != null ? this.playtimeStorage.getPlaytime(playerUUID) : 0L;
      
      // Obtener tiempo de esta sesión
      NexusProteccionesScoreboardService.TrackedHud tracked = (NexusProteccionesScoreboardService.TrackedHud)this.huds.get(playerUUID);
      long sessionTime = 0L;
      if (tracked != null) {
         long join = tracked.joinedAtMs;
         long currentTime = System.currentTimeMillis();
         sessionTime = Math.max(0L, currentTime - join);
      }
      
      // Tiempo total = tiempo guardado + tiempo de esta sesión
      long totalTime = savedPlaytime + sessionTime;
      
      long seconds = totalTime / 1000L;
      long hours = seconds / 3600L;
      long minutes = seconds % 3600L / 60L;
      long secs = seconds % 60L;
      return String.format("%02dh %02dm %02ds", hours, minutes, secs);
   }

   private String formatPos(Player player, NexusProteccionesScoreboardService.Axis axis) {
      if (player != null && player.getTransformComponent() != null && player.getTransformComponent().getPosition() != null) {
         double var10000;
         switch(axis.ordinal()) {
         case 0:
            var10000 = player.getTransformComponent().getPosition().getX();
            break;
         case 1:
            var10000 = player.getTransformComponent().getPosition().getY();
            break;
         case 2:
            var10000 = player.getTransformComponent().getPosition().getZ();
            break;
         default:
            throw new MatchException((String)null, (Throwable)null);
         }

         double value = var10000;
         String var6;
         switch(axis.ordinal()) {
         case 0:
            var6 = "X: ";
            break;
         case 1:
            var6 = "Y: ";
            break;
         case 2:
            var6 = "Z: ";
            break;
         default:
            throw new MatchException((String)null, (Throwable)null);
         }

         String prefix = var6;
         return prefix + (int)Math.round(value);
      } else {
         return "0";
      }
   }

   private String formatTps(Player player) {
      if (player != null && player.getWorld() != null) {
         NexusProteccionesScoreboardService.TrackedHud tracked = (NexusProteccionesScoreboardService.TrackedHud)this.huds.get(player.getUuid());
         long tickNow = player.getWorld().getTick();
         long timeNow = System.currentTimeMillis();
         if (tracked == null) {
            return "20.0";
         } else {
            long tickDelta = tickNow - tracked.lastWorldTick;
            long timeDelta = timeNow - tracked.lastTickTimeMs;
            if (tickDelta > 0L && timeDelta > 0L) {
               double tps = (double)tickDelta / ((double)timeDelta / 1000.0D);
               tracked.lastWorldTick = tickNow;
               tracked.lastTickTimeMs = timeNow;
               return String.format("%.1f", Math.max(0.0D, Math.min(20.0D, tps)));
            } else {
               tracked.lastWorldTick = tickNow;
               tracked.lastTickTimeMs = timeNow;
               return "20.0";
            }
         }
      } else {
         return "20.0";
      }
   }

   private String formatBalance(Player player) {
      if (player == null) {
         return "$0";
      }
      
      PlayerRef ref = player.getPlayerRef();
      if (ref == null) {
         return "$0";
      }
      
      UUID playerUUID = ref.getUuid();
      if (playerUUID == null) {
         return "$0";
      }
      
      // Usar EconomyManager para obtener el balance
      long balance = EconomyManager.getInstance().getBalance(playerUUID);
      
      // Formatear con separadores de miles y símbolo $
      return "$" + String.format("%,d", balance);
   }

   private String formatGameMode(Player player) {
      return player != null && player.getGameMode() != null ? player.getGameMode().name() : "SURVIVAL";
   }

   private String formatWorldTick(Player player) {
      return player != null && player.getWorld() != null ? Long.toString(player.getWorld().getTick()) : "0";
   }

   private String formatChunk(Player player, NexusProteccionesScoreboardService.Axis axis) {
      if (player != null && player.getTransformComponent() != null && player.getTransformComponent().getPosition() != null) {
         double var10000;
         switch(axis.ordinal()) {
         case 0:
            var10000 = player.getTransformComponent().getPosition().getX();
            break;
         case 2:
            var10000 = player.getTransformComponent().getPosition().getZ();
            break;
         default:
            var10000 = 0.0D;
         }

         double value = var10000;
         int chunk = (int)Math.floor(value / 16.0D);
         return Integer.toString(chunk);
      } else {
         return "0";
      }
   }

   private String formatUuid(Player player) {
      return player != null && player.getUuid() != null ? player.getUuid().toString() : "";
   }

   private List<String> sanitizeLines(List<String> requestedLines) {
      List<String> sanitized = new ArrayList();
      if (requestedLines != null) {
         int limit = Math.min(12, Math.max(1, this.config.maxLines()));
         Iterator var4 = requestedLines.iterator();

         while(var4.hasNext()) {
            String line = (String)var4.next();
            if (sanitized.size() >= limit) {
               break;
            }

            sanitized.add(line != null ? line : "");
         }
      }

      this.trimTrailingEmpty(sanitized);
      return sanitized;
   }

   private void trimTrailingEmpty(List<String> lines) {
      while(true) {
         if (!lines.isEmpty()) {
            String last = (String)lines.get(lines.size() - 1);
            if (last == null || last.isEmpty()) {
               lines.remove(lines.size() - 1);
               continue;
            }
         }

         return;
      }
   }

   private NexusProteccionesScoreboardService.BoldResult stripBoldMarkers(String raw) {
      if (raw != null && !raw.isEmpty()) {
         StringBuilder builder = new StringBuilder();
         boolean inside = false;
         boolean pairFound = false;
         char[] var5 = raw.toCharArray();
         int var6 = var5.length;

         for(int var7 = 0; var7 < var6; ++var7) {
            char c = var5[var7];
            if (c == '*') {
               if (inside) {
                  pairFound = true;
               }

               inside = !inside;
            } else {
               builder.append(c);
            }
         }

         return new NexusProteccionesScoreboardService.BoldResult(builder.toString(), pairFound);
      } else {
         return new NexusProteccionesScoreboardService.BoldResult("", false);
      }
   }

   private List<ScoreboardView.LineSegment> parseSegments(String value) {
      List<ScoreboardView.LineSegment> segments = new ArrayList();
      String content = value != null ? value : "";
      String currentColor = "";
      StringBuilder builder = new StringBuilder();
      int i = 0;

      while(true) {
         while(i < content.length()) {
            char c = content.charAt(i);
            if (c == '[') {
               int close = content.indexOf(93, i);
               if (close > i + 1) {
                  String candidate = content.substring(i + 1, close);
                  String normalized = this.normalizeColor(candidate);
                  if (!normalized.isEmpty()) {
                     if (builder.length() > 0) {
                        segments.add(new ScoreboardView.LineSegment(builder.toString(), currentColor));
                        builder.setLength(0);
                     }

                     currentColor = normalized;
                     i = close + 1;
                     continue;
                  }
               }
            }

            builder.append(c);
            ++i;
         }

         if (builder.length() > 0) {
            segments.add(new ScoreboardView.LineSegment(builder.toString(), currentColor));
         }

         if (segments.isEmpty()) {
            segments.add(new ScoreboardView.LineSegment("", currentColor));
         }

         return segments;
      }
   }

   private String normalizeColor(String raw) {
      if (raw == null) {
         return "";
      } else {
         String trimmed = raw.trim();
         if (trimmed.isEmpty()) {
            return "";
         } else {
            String candidate = trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
            if (candidate.length() != 6) {
               return "";
            } else {
               char[] var4 = candidate.toCharArray();
               int var5 = var4.length;

               for(int var6 = 0; var6 < var5; ++var6) {
                  char c = var4[var6];
                  if (Character.digit(c, 16) < 0) {
                     return "";
                  }
               }

               return "#" + candidate.toLowerCase();
            }
         }
      }
   }

   private NexusProteccionesScoreboardService.LineParts decodeLine(String raw) {
      if (raw == null) {
         return new NexusProteccionesScoreboardService.LineParts("", "");
      } else {
         String color = "";
         String text = raw;
         if (raw.startsWith("[") && raw.length() > 8) {
            int close = raw.indexOf(93);
            if (close > 1) {
               String candidate = raw.substring(1, close);
               String normalized = this.normalizeColor(candidate);
               if (!normalized.isEmpty()) {
                  color = normalized;
                  text = raw.substring(close + 1);
               }
            }
         }

         return new NexusProteccionesScoreboardService.LineParts(color, text);
      }
   }

   private String sanitizeTitle(String requestedTitle) {
      return requestedTitle != null && !requestedTitle.trim().isEmpty() ? requestedTitle.trim() : this.config.title();
   }

   private String safePlayerName(Player player) {
      if (player == null) {
         return "Player";
      } else {
         String name = player.getDisplayName();
         return name != null ? name : "Player";
      }
   }

   private String safeWorld(Player player) {
      if (player == null) {
         return "world";
      } else {
         World world = player.getWorld();
         return world != null && world.getName() != null && !world.getName().isEmpty() ? world.getName() : "world";
      }
   }

   private static final class EconomyBalanceSource {
      private static final String MONEY_COMPONENT_CLASS = "com.ryukazan.economy.MoneyComponent";
      private static final String TYPE_FIELD_NAME = "TYPE";
      private static final String BALANCE_FIELD_NAME = "balance";
      private volatile ComponentType moneyType;
      private volatile Field balanceField;
      private volatile Method componentGetter;

      EconomyBalanceSource() {
         this.refresh();
      }

      long getBalance(Player player) {
         if (player == null) {
            return 0L;
         } else {
            this.ensureInitialized();
            ComponentType type = this.moneyType;
            Method getter = this.componentGetter;
            Field balance = this.balanceField;
            if (type != null && getter != null && balance != null) {
               EntityStore store = player.getWorld() != null ? player.getWorld().getEntityStore() : null;
               PlayerRef ref = player.getPlayerRef();
               if (store != null && ref != null) {
                  Object component = this.invokeGetter(getter, store, ref, type);
                  if (component == null) {
                     return 0L;
                  } else {
                     Object rawBalance = this.readBalance(balance, component);
                     if (rawBalance instanceof Number) {
                        Number number = (Number)rawBalance;
                        return number.longValue();
                     } else {
                        if (rawBalance != null) {
                           try {
                              return Long.parseLong(rawBalance.toString());
                           } catch (NumberFormatException var10) {
                           }
                        }

                        return 0L;
                     }
                  }
               } else {
                  return 0L;
               }
            } else {
               return 0L;
            }
         }
      }

      private void ensureInitialized() {
         if (this.moneyType == null || this.componentGetter == null || this.balanceField == null) {
            this.refresh();
         }
      }

      private void refresh() {
         if (this.componentGetter == null) {
            this.componentGetter = this.findComponentGetter();
         }

         try {
            Class<?> moneyClass = Class.forName("com.ryukazan.economy.MoneyComponent");
            Field balance = moneyClass.getField("balance");
            balance.setAccessible(true);
            this.balanceField = balance;
            Field typeField = moneyClass.getField("TYPE");
            Object typeValue = typeField.get((Object)null);
            if (typeValue instanceof ComponentType) {
               ComponentType componentType = (ComponentType)typeValue;
               this.moneyType = componentType;
            }
         } catch (NoSuchFieldException | IllegalAccessException | ClassNotFoundException var6) {
         }

      }

      private Method findComponentGetter() {
         Method[] var1 = EntityStore.class.getMethods();
         int var2 = var1.length;

         for(int var3 = 0; var3 < var2; ++var3) {
            Method method = var1[var3];
            if ("getComponent".equals(method.getName())) {
               Class<?>[] params = method.getParameterTypes();
               if (params.length == 2 && ComponentType.class.isAssignableFrom(params[1])) {
                  method.setAccessible(true);
                  return method;
               }
            }
         }

         return null;
      }

      private Object invokeGetter(Method getter, EntityStore store, PlayerRef ref, ComponentType type) {
         try {
            return getter.invoke(store, ref, type);
         } catch (Exception var6) {
            return null;
         }
      }

      private Object readBalance(Field field, Object component) {
         try {
            return field.get(component);
         } catch (IllegalAccessException var4) {
            return null;
         }
      }
   }

   private static final class TrackedHud {
      final Player player;
      final PlayerRef ref;
      final NexusProteccionesScoreboardHud hud;
      final long joinedAtMs;
      long lastWorldTick;
      long lastTickTimeMs;

      TrackedHud(Player player, PlayerRef ref, NexusProteccionesScoreboardHud hud) {
         this.player = player;
         this.ref = ref;
         this.hud = hud;
         this.joinedAtMs = System.currentTimeMillis();
         this.lastTickTimeMs = System.currentTimeMillis();
         this.lastWorldTick = player != null && player.getWorld() != null ? player.getWorld().getTick() : 0L;
      }
   }

   private static record LineParts(String color, String text) {
      private LineParts(String color, String text) {
         this.color = color;
         this.text = text;
      }

      public String color() {
         return this.color;
      }

      public String text() {
         return this.text;
      }
   }

   private static record BoldResult(String text, boolean bold) {
      private BoldResult(String text, boolean bold) {
         this.text = text;
         this.bold = bold;
      }

      public String text() {
         return this.text;
      }

      public boolean bold() {
         return this.bold;
      }
   }

   private static enum Axis {
      X,
      Y,
      Z;
      private static NexusProteccionesScoreboardService.Axis[] $values() {
         return new NexusProteccionesScoreboardService.Axis[]{X, Y, Z};
      }
   }
   
   private void loadPlaytimeStorage() {
      try {
         if (Files.exists(this.playtimeStoragePath, new LinkOption[0])) {
            this.playtimeStorage = RawJsonReader.readSync(this.playtimeStoragePath, PlaytimeStorage.CODEC, this.logger);
            if (this.playtimeStorage == null) {
               this.playtimeStorage = new PlaytimeStorage();
            }
            this.logger.at(java.util.logging.Level.INFO).log("Playtime storage cargado desde: " + this.playtimeStoragePath);
         } else {
            this.playtimeStorage = new PlaytimeStorage();
            this.savePlaytimeStorage();
            this.logger.at(java.util.logging.Level.INFO).log("Playtime storage creado nuevo en: " + this.playtimeStoragePath);
         }
      } catch (IOException e) {
         this.logger.at(java.util.logging.Level.WARNING).log("Error al cargar playtime storage: " + e.getMessage());
         this.playtimeStorage = new PlaytimeStorage();
      }
   }
   
   private void savePlaytimeStorage() {
      try {
         if (this.playtimeStorage == null) {
            this.playtimeStorage = new PlaytimeStorage();
         }
         Files.createDirectories(this.playtimeStoragePath.getParent());
         BsonUtil.writeSync(this.playtimeStoragePath, PlaytimeStorage.CODEC, this.playtimeStorage, this.logger);
         this.playtimeDirty = false;
         this.logger.at(java.util.logging.Level.FINE).log("Playtime storage guardado en: " + this.playtimeStoragePath);
      } catch (IOException e) {
         this.logger.at(java.util.logging.Level.WARNING).log("Error al guardar playtime storage: " + e.getMessage());
      }
   }
   
   private void loadPlayerPlaytime(UUID playerUUID) {
      if (playerUUID == null) {
         return;
      }
      
      if (this.playtimeStorage == null) {
         this.loadPlaytimeStorage();
      }
      
      if (this.playtimeStorage == null) {
         return;
      }
      
      long savedPlaytime = this.playtimeStorage.getPlaytime(playerUUID);
      
      if (savedPlaytime > 0) {
      }
      
      this.lastSavedPlaytime.put(playerUUID, 0L);
      
   }
   
   private void savePlayerPlaytime(UUID playerUUID, long joinedAtMs) {
      if (playerUUID == null) {
         return;
      }
      
      if (this.playtimeStorage == null) {
         this.playtimeStorage = new PlaytimeStorage();
      }
      
      long currentTime = System.currentTimeMillis();
      long sessionTime = Math.max(0L, currentTime - joinedAtMs);
      
      if (sessionTime > 0) {
         Long lastSaved = this.lastSavedPlaytime.get(playerUUID);
         long timeToAdd = sessionTime;
         
         if (lastSaved != null) {
            timeToAdd = sessionTime - lastSaved;
         }
         
         if (timeToAdd > 0) {
            long currentTotal = this.playtimeStorage.getPlaytime(playerUUID);
            long newTotal = currentTotal + timeToAdd;
            
            this.playtimeStorage.setPlaytime(playerUUID, newTotal);
            
            this.lastSavedPlaytime.put(playerUUID, sessionTime);
            
            this.playtimeDirty = true;
         }
      }
   }
   
   private void savePlaytimeIfDirty() {
      if (this.playtimeDirty && this.playtimeStorage != null) {
         for (Map.Entry<UUID, NexusProteccionesScoreboardService.TrackedHud> entry : this.huds.entrySet()) {
            UUID playerUUID = entry.getKey();
            NexusProteccionesScoreboardService.TrackedHud tracked = entry.getValue();
            if (tracked != null && playerUUID != null) {
               this.savePlayerPlaytime(playerUUID, tracked.joinedAtMs);
            }
         }
         
         this.savePlaytimeStorage();
      }
   }
}
