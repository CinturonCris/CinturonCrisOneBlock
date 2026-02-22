package org.CinturonCris.plugin.scoreboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public final class NexusProteccionesScoreboardConfig {
   private static final int HARD_MAX_LINES = 12;
   private final String title;
   private final int maxLines;
   private final long refreshMillis;
   private final List<String> lines;
   private final Path dataDir;
   private final int offsetRight;
   private final int offsetTop;
   private final boolean dividerVisible;

   private NexusProteccionesScoreboardConfig(String title, int maxLines, long refreshMillis, List<String> lines, Path dataDir, int offsetRight, int offsetTop, boolean dividerVisible) {
      this.title = title;
      this.maxLines = maxLines;
      this.refreshMillis = refreshMillis;
      this.lines = lines;
      this.dataDir = dataDir;
      this.offsetRight = offsetRight;
      this.offsetTop = offsetTop;
      this.dividerVisible = dividerVisible;
   }

   String title() {
      return this.title;
   }

   int maxLines() {
      return this.maxLines;
   }

   public long refreshMillis() {
      return this.refreshMillis;
   }

   List<String> lines() {
      return this.lines;
   }

   Path dataDir() {
      return this.dataDir;
   }

   int offsetRight() {
      return this.offsetRight;
   }

   int offsetTop() {
      return this.offsetTop;
   }

   boolean showDivider() {
      return this.dividerVisible;
   }

   public static NexusProteccionesScoreboardConfig load(Path dataDir) {
      if (dataDir == null) {
         dataDir = Path.of("CinturonCrisOneblock", new String[0]);
      }

      Path configPath = dataDir.resolve("config.yaml");
      NexusProteccionesScoreboardConfig defaults = defaults(dataDir);

      try {
         Files.createDirectories(configPath.getParent());
      } catch (IOException var28) {
      }

      if (!Files.exists(configPath, new LinkOption[0])) {
         writeDefault(configPath, defaults);
         return defaults;
      } else {
         String title = defaults.title;
         int maxLines = defaults.maxLines;
         long refreshMillis = defaults.refreshMillis;
         List<String> parsedLines = new ArrayList();
         int offsetRight = defaults.offsetRight;
         int offsetTop = defaults.offsetTop;
         boolean dividerVisible = defaults.dividerVisible;
         boolean inLines = false;

         try {
            BufferedReader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8);

            try {
               label134:
               while(true) {
                  while(true) {
                     String line;
                     do {
                        do {
                           String raw;
                           if ((raw = reader.readLine()) == null) {
                              break label134;
                           }

                           line = raw.trim();
                        } while(line.isEmpty());
                     } while(line.startsWith("#"));

                     if (line.startsWith("lines:")) {
                        inLines = true;
                     } else if (inLines && line.startsWith("-")) {
                        String value = line.substring(1).trim();
                        value = trimQuotes(value);
                        if (!value.isEmpty()) {
                           parsedLines.add(value);
                        }
                     } else {
                        inLines = false;
                        int sep = line.indexOf(58);
                        if (sep >= 0) {
                           String key = line.substring(0, sep).trim();
                           String value = trimQuotes(line.substring(sep + 1).trim());
                           byte var20 = -1;
                           switch(key.hashCode()) {
                           case -1960691774:
                              if (key.equals("offsetTop")) {
                                 var20 = 5;
                              }
                              break;
                           case 110371416:
                              if (key.equals("title")) {
                                 var20 = 0;
                              }
                              break;
                           case 351040292:
                              if (key.equals("refreshSeconds")) {
                                 var20 = 2;
                              }
                              break;
                           case 390232059:
                              if (key.equals("maxLines")) {
                                 var20 = 3;
                              }
                              break;
                           case 1263817033:
                              if (key.equals("offsetRight")) {
                                 var20 = 4;
                              }
                              break;
                           case 1494251289:
                              if (key.equals("dividerVisible")) {
                                 var20 = 6;
                              }
                              break;
                           case 2062477660:
                              if (key.equals("showDivider")) {
                                 var20 = 7;
                              }
                              break;
                           }

                           switch(var20) {
                           case 0:
                              title = value;
                              break;
                           case 2:
                              try {
                                 double seconds = Double.parseDouble(value);
                                 refreshMillis = (long)Math.max(100.0D, seconds * 1000.0D);
                              } catch (NumberFormatException var27) {
                              }
                              break;
                           case 3:
                              try {
                                 maxLines = Integer.parseInt(value);
                              } catch (NumberFormatException var26) {
                              }
                              break;
                           case 4:
                              try {
                                 offsetRight = Integer.parseInt(value);
                              } catch (NumberFormatException var25) {
                              }
                              break;
                           case 5:
                              try {
                                 offsetTop = Integer.parseInt(value);
                              } catch (NumberFormatException var24) {
                              }
                              break;
                           case 6:
                           case 7:
                              if (!value.isEmpty()) {
                                 dividerVisible = Boolean.parseBoolean(value);
                              }
                              break;
                           }
                        }
                     }
                  }
               }
            } catch (Throwable var29) {
               if (reader != null) {
                  try {
                     reader.close();
                  } catch (Throwable var23) {
                     var29.addSuppressed(var23);
                  }
               }

               throw var29;
            }

            if (reader != null) {
               reader.close();
            }
         } catch (IOException var30) {
            System.out.println("[CinturonCrisOneblock] Failed to read config.yaml, using defaults: " + var30.getMessage());
            return defaults;
         }

         if (parsedLines.isEmpty()) {
            parsedLines.addAll(defaults.lines);
         }

         int cappedLines = Math.max(1, Math.min(12, maxLines));
         long cappedRefresh = Math.max(250L, refreshMillis);
          NexusProteccionesScoreboardConfig loaded = new NexusProteccionesScoreboardConfig(title, cappedLines, cappedRefresh, Collections.unmodifiableList(parsedLines), dataDir, offsetRight, offsetTop, dividerVisible);
         try {
            String content = String.join("\n", Files.readAllLines(configPath, StandardCharsets.UTF_8));
            if (!content.contains("dividerVisible")) {
               persist(loaded);
            }
         } catch (IOException ignored) {
         }
         return loaded;
      }
   }

   private static NexusProteccionesScoreboardConfig defaults(Path dataDir) {
      List<String> defaults = new ArrayList<>();

      defaults.add("[#7adfff]Welcome to [#6a0dad]CinturonCris Oneblock[#7adfff]!");
      defaults.add(" ");
      defaults.add("[#ffffff]Player: [#9fffe0]{player}");
      defaults.add("[#ffffff]Money: [#ffd54f]{money}");
      defaults.add("         [#00e676]/shop");
      defaults.add("[#ffffff]Time: [#9fffe0]{playtime}");
      defaults.add("[#ffffff]Online: [#9fffe0]{online}/{max_players}");
      defaults.add(" ");
      defaults.add("[#ffffff]Coordinates: [#9fffe0]{pos_x} {pos_y} {pos_z}");
      defaults.add(" ");
      defaults.add("[#ffb703]          *IP: play.nexushytale.com*");
      
      return new NexusProteccionesScoreboardConfig(
          "CinturonCris Oneblock",
          10,
          1000L,
          Collections.unmodifiableList(defaults),
          dataDir,
          24,
          140,
          true
      );
  }
  
   private static String trimQuotes(String value) {
      if (value != null && !value.isEmpty()) {
         value = value.trim();
         return (value.startsWith("\"") && value.endsWith("\"") || value.startsWith("'") && value.endsWith("'")) && value.length() >= 2 ? value.substring(1, value.length() - 1) : value;
      } else {
         return "";
      }
   }

   private static void writeDefault(Path path, NexusProteccionesScoreboardConfig defaults) {
      List<String> lines = new ArrayList();
      lines.add("title: \"" + defaults.title + "\"");
      lines.add("refreshSeconds: 1.0");
      lines.add("maxLines: " + defaults.maxLines);
      lines.add("dividerVisible: " + defaults.dividerVisible);
      lines.add("lines:");
      Iterator var3 = defaults.lines.iterator();

      while(var3.hasNext()) {
         String line = (String)var3.next();
         lines.add("  - \"" + line.replace("\"", "\\\"") + "\"");
      }

      persist(path, lines);
   }

   public NexusProteccionesScoreboardConfig withLines(List<String> newLines) {
      return new NexusProteccionesScoreboardConfig(this.title, this.maxLines, this.refreshMillis, Collections.unmodifiableList(new ArrayList(newLines)), this.dataDir, this.offsetRight, this.offsetTop, this.dividerVisible);
   }

   public NexusProteccionesScoreboardConfig withTitleAndLines(String newTitle, List<String> newLines) {
      String updatedTitle = newTitle != null && !newTitle.isEmpty() ? newTitle : this.title;
      return new NexusProteccionesScoreboardConfig(updatedTitle, this.maxLines, this.refreshMillis, Collections.unmodifiableList(new ArrayList(newLines)), this.dataDir, this.offsetRight, this.offsetTop, this.dividerVisible);
   }

   public NexusProteccionesScoreboardConfig withOffsets(int newOffsetRight, int newOffsetTop) {
      return new NexusProteccionesScoreboardConfig(this.title, this.maxLines, this.refreshMillis, this.lines, this.dataDir, Math.max(0, newOffsetRight), Math.max(0, newOffsetTop), this.dividerVisible);
   }

   public NexusProteccionesScoreboardConfig withDividerVisible(boolean visible) {
      return new NexusProteccionesScoreboardConfig(this.title, this.maxLines, this.refreshMillis, this.lines, this.dataDir, this.offsetRight, this.offsetTop, visible);
   }

   public static void persist(NexusProteccionesScoreboardConfig cfg) {
      Path path = cfg.dataDir().resolve("config.yaml");
      List<String> lines = new ArrayList();
      lines.add("title: \"" + cfg.title + "\"");
      double var10001 = (double)cfg.refreshMillis;
      lines.add("refreshSeconds: " + var10001 / 1000.0D);
      lines.add("maxLines: " + cfg.maxLines);
      lines.add("offsetRight: " + cfg.offsetRight);
      lines.add("offsetTop: " + cfg.offsetTop);
      lines.add("dividerVisible: " + cfg.dividerVisible);
      lines.add("lines:");
      Iterator var3 = cfg.lines.iterator();

      while(var3.hasNext()) {
         String line = (String)var3.next();
         lines.add("  - \"" + line.replace("\"", "\\\"") + "\"");
      }

      persist(path, lines);
   }

   private static void persist(Path path, List<String> lines) {
      try {
         Files.createDirectories(path.getParent());
         Files.write(path, lines, StandardCharsets.UTF_8);
      } catch (IOException var3) {
            System.out.println("[CinturonCrisOneblock] Could not write config.yaml: " + var3.getMessage());
      }

   }
}
