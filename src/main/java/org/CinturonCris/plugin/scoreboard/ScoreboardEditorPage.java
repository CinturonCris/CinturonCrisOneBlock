package org.CinturonCris.plugin.scoreboard;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.ArrayList;
import java.util.List;

public final class ScoreboardEditorPage extends InteractiveCustomUIPage<ScoreboardEditorPage.EditorEventData> {
   private final PlayerRef playerRef;
   private final NexusProteccionesScoreboardService service;
   private final NexusProteccionesScoreboardConfig config;
   private final List<String> lines;

   public ScoreboardEditorPage(PlayerRef playerRef, NexusProteccionesScoreboardService service, NexusProteccionesScoreboardConfig config, List<String> lines) {
      super(playerRef, CustomPageLifetime.CanDismissOrCloseThroughInteraction, ScoreboardEditorPage.EditorEventData.CODEC);
      this.playerRef = playerRef;
      this.service = service;
      this.config = config;
      this.lines = lines;
   }

   public void build(Ref<EntityStore> ref, UICommandBuilder builder, UIEventBuilder events, Store<EntityStore> store) {
      builder.append("Pages/ScoreboardEditor.ui");
      builder.set("#EditorRoot.Visible", true);
      ScoreboardEditorPage.LineParts titleParts = this.parseLine(this.config.title());
      builder.set("#EditorTitle.Text", titleParts.text());
      builder.set("#TitleInput.Value", titleParts.text());
      builder.set("#TitleColorHex.Value", titleParts.color().isEmpty() ? "#f6f8ff" : titleParts.color());
      builder.set("#PlaceholderHint.Text", "Placeholders: " + this.service.placeholdersLine());
      int var10002 = this.config.maxLines();
      builder.set("#LimitHint.Text", "Lines displayed: " + Math.min(var10002, 12));
      int max = Math.min(12, Math.max(1, this.config.maxLines()));

      String key;
      for(int i = 0; i < 12; ++i) {
         String rowSelector = "#Line" + (i + 1) + "Row.Visible";
         String valueSelector = "#Line" + (i + 1) + "Input.Value";
         key = "#Line" + (i + 1) + "Color.Value";
         boolean withinLimit = i < max;
         builder.set(rowSelector, withinLimit);
         ScoreboardEditorPage.LineParts parts = i < this.lines.size() ? this.parseLine((String)this.lines.get(i)) : new ScoreboardEditorPage.LineParts("", "");
         builder.set(valueSelector, parts.text());
         builder.set(key, parts.color());
      }

      EventData apply = (new EventData()).append("Action", "apply");
      EventData save = (new EventData()).append("Action", "save");
      apply.append("@Title", "#TitleInput.Value");
      save.append("@Title", "#TitleInput.Value");
      apply.append("@TitleColorHex", "#TitleColorHex.Value");
      save.append("@TitleColorHex", "#TitleColorHex.Value");

      for(int i = 0; i < 12; ++i) {
         key = "@Line" + (i + 1);
         String selector = "#Line" + (i + 1) + "Input.Value";
         String colorHexKey = "@ColorHex" + (i + 1);
         String colorSelector = "#Line" + (i + 1) + "Color.Value";
         apply.append(key, selector);
         save.append(key, selector);
         apply.append(colorHexKey, colorSelector);
         save.append(colorHexKey, colorSelector);
      }

      events.addEventBinding(CustomUIEventBindingType.Activating, "#ApplyButton", apply, false);
      events.addEventBinding(CustomUIEventBindingType.Activating, "#SaveButton", save, false);
      events.addEventBinding(CustomUIEventBindingType.Activating, "#ReloadButton", (new EventData()).append("Action", "reload"), false);
      events.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", (new EventData()).append("Action", "close"), false);
   }

   public void handleDataEvent(Ref<EntityStore> ref, Store<EntityStore> store, ScoreboardEditorPage.EditorEventData data) {
      if (data != null && data.action != null) {
         ScoreboardEditorPage.EditorSubmission submission = this.collect(data);
         String var5 = data.action;
         byte var6 = -1;
         switch(var5.hashCode()) {
         case -934641255:
            if (var5.equals("reload")) {
               var6 = 2;
            }
            break;
         case 3522941:
            if (var5.equals("save")) {
               var6 = 1;
            }
            break;
         case 93029230:
            if (var5.equals("apply")) {
               var6 = 0;
            }
            break;
         case 94756344:
            if (var5.equals("close")) {
               var6 = 3;
            }
         }

         switch(var6) {
         case 0:
            this.service.applyEditorUpdate(submission.title(), submission.lines(), submission.offsetRight(), submission.offsetTop(), false);
            break;
         case 1:
            this.service.applyEditorUpdate(submission.title(), submission.lines(), submission.offsetRight(), submission.offsetTop(), true);
            this.close();
            break;
         case 2:
            this.service.reloadConfig();
            this.close();
            break;
         case 3:
            this.close();
         }

      }
   }

   private ScoreboardEditorPage.EditorSubmission collect(ScoreboardEditorPage.EditorEventData data) {
      List<String> values = new ArrayList();
      values.add(this.encodeLine(this.resolveColor(data.colorHex1), data.line1));
      values.add(this.encodeLine(this.resolveColor(data.colorHex2), data.line2));
      values.add(this.encodeLine(this.resolveColor(data.colorHex3), data.line3));
      values.add(this.encodeLine(this.resolveColor(data.colorHex4), data.line4));
      values.add(this.encodeLine(this.resolveColor(data.colorHex5), data.line5));
      values.add(this.encodeLine(this.resolveColor(data.colorHex6), data.line6));
      values.add(this.encodeLine(this.resolveColor(data.colorHex7), data.line7));
      values.add(this.encodeLine(this.resolveColor(data.colorHex8), data.line8));
      values.add(this.encodeLine(this.resolveColor(data.colorHex9), data.line9));
      values.add(this.encodeLine(this.resolveColor(data.colorHex10), data.line10));
      values.add(this.encodeLine(this.resolveColor(data.colorHex11), data.line11));
      values.add(this.encodeLine(this.resolveColor(data.colorHex12), data.line12));
      return new ScoreboardEditorPage.EditorSubmission(this.encodeTitle(this.resolveColor(data.titleColorHex), this.safe(data.title)), values, this.config.offsetRight(), this.config.offsetTop());
   }

   private String safe(String value) {
      return value != null ? value : "";
   }

   private String encodeLine(String color, String text) {
      String sanitizedColor = this.sanitizeColor(color);
      String sanitizedText = this.safe(text);
      if (!sanitizedText.isEmpty() && this.textStartsWithColorSegment(sanitizedText)) {
         return sanitizedText;
      } else {
         return !sanitizedColor.isEmpty() ? "[" + sanitizedColor + "]" + sanitizedText : sanitizedText;
      }
   }

   private boolean textStartsWithColorSegment(String raw) {
      if (raw != null && raw.length() >= 8 && raw.charAt(0) == '[') {
         int close = raw.indexOf(93);
         if (close > 1 && close <= 8) {
            String maybeColor = raw.substring(1, close);
            return !this.sanitizeColor(maybeColor).isEmpty();
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private String sanitizeColor(String raw) {
      if (raw == null) {
         return "";
      } else {
         String trimmed = raw.trim();
         if (trimmed.isEmpty()) {
            return "";
         } else {
            if (trimmed.startsWith("#")) {
               trimmed = trimmed.substring(1);
            }

            if (trimmed.length() != 6) {
               return "";
            } else {
               char[] var3 = trimmed.toCharArray();
               int var4 = var3.length;

               for(int var5 = 0; var5 < var4; ++var5) {
                  char c = var3[var5];
                  if (Character.digit(c, 16) < 0) {
                     return "";
                  }
               }

               return "#" + trimmed.toLowerCase();
            }
         }
      }
   }

   private ScoreboardEditorPage.LineParts parseLine(String raw) {
      if (raw == null) {
         return new ScoreboardEditorPage.LineParts("", "");
      } else {
         String color = "";
         String text = raw;
         if (raw.startsWith("[") && raw.length() > 8) {
            int close = raw.indexOf(93);
            if (close > 1) {
               String maybeColor = raw.substring(1, close);
               String sanitizedColor = this.sanitizeColor(maybeColor);
               if (!sanitizedColor.isEmpty()) {
                  color = sanitizedColor;
                  text = raw.substring(close + 1);
               }
            }
         }

         return new ScoreboardEditorPage.LineParts(color, this.safe(text));
      }
   }

   private String encodeTitle(String color, String title) {
      String sanitizedColor = this.sanitizeColor(color);
      return !sanitizedColor.isEmpty() ? "[" + sanitizedColor + "]" + title : title;
   }

   private String resolveColor(String hexValue) {
      String hex = this.sanitizeColor(hexValue);
      return !hex.isEmpty() ? hex : "";
   }

   private int parseIntOrDefault(String raw, int fallback) {
      if (raw == null) {
         return fallback;
      } else {
         try {
            String cleaned = raw.trim();
            return cleaned.isEmpty() ? fallback : Integer.parseInt(cleaned);
         } catch (NumberFormatException var4) {
            return fallback;
         }
      }
   }

   @SuppressWarnings("unchecked")
   static final class EditorEventData {
      static final BuilderCodec<ScoreboardEditorPage.EditorEventData> CODEC;
      private String action;
      private String title;
      private String titleColorHex;
      private String line1;
      private String line2;
      private String line3;
      private String line4;
      private String line5;
      private String line6;
      private String line7;
      private String line8;
      private String line9;
      private String line10;
      private String line11;
      private String line12;
      private String colorHex1;
      private String colorHex2;
      private String colorHex3;
      private String colorHex4;
      private String colorHex5;
      private String colorHex6;
      private String colorHex7;
      private String colorHex8;
      private String colorHex9;
      private String colorHex10;
      private String colorHex11;
      private String colorHex12;
      private String offsetRight;
      private String offsetTop;

      static {
         BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData> builder = BuilderCodec.builder(ScoreboardEditorPage.EditorEventData.class, ScoreboardEditorPage.EditorEventData::new);
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("Action", Codec.STRING), (e, v) -> {
            e.action = v;
         }, (e) -> {
            return e.action;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Title", Codec.STRING), (e, v) -> {
            e.title = v;
         }, (e) -> {
            return e.title;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line1", Codec.STRING), (e, v) -> {
            e.line1 = v;
         }, (e) -> {
            return e.line1;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line2", Codec.STRING), (e, v) -> {
            e.line2 = v;
         }, (e) -> {
            return e.line2;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line3", Codec.STRING), (e, v) -> {
            e.line3 = v;
         }, (e) -> {
            return e.line3;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line4", Codec.STRING), (e, v) -> {
            e.line4 = v;
         }, (e) -> {
            return e.line4;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line5", Codec.STRING), (e, v) -> {
            e.line5 = v;
         }, (e) -> {
            return e.line5;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line6", Codec.STRING), (e, v) -> {
            e.line6 = v;
         }, (e) -> {
            return e.line6;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line7", Codec.STRING), (e, v) -> {
            e.line7 = v;
         }, (e) -> {
            return e.line7;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line8", Codec.STRING), (e, v) -> {
            e.line8 = v;
         }, (e) -> {
            return e.line8;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line9", Codec.STRING), (e, v) -> {
            e.line9 = v;
         }, (e) -> {
            return e.line9;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line10", Codec.STRING), (e, v) -> {
            e.line10 = v;
         }, (e) -> {
            return e.line10;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line11", Codec.STRING), (e, v) -> {
            e.line11 = v;
         }, (e) -> {
            return e.line11;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@Line12", Codec.STRING), (e, v) -> {
            e.line12 = v;
         }, (e) -> {
            return e.line12;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex1", Codec.STRING), (e, v) -> {
            e.colorHex1 = v;
         }, (e) -> {
            return e.colorHex1;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex2", Codec.STRING), (e, v) -> {
            e.colorHex2 = v;
         }, (e) -> {
            return e.colorHex2;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex3", Codec.STRING), (e, v) -> {
            e.colorHex3 = v;
         }, (e) -> {
            return e.colorHex3;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex4", Codec.STRING), (e, v) -> {
            e.colorHex4 = v;
         }, (e) -> {
            return e.colorHex4;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex5", Codec.STRING), (e, v) -> {
            e.colorHex5 = v;
         }, (e) -> {
            return e.colorHex5;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex6", Codec.STRING), (e, v) -> {
            e.colorHex6 = v;
         }, (e) -> {
            return e.colorHex6;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex7", Codec.STRING), (e, v) -> {
            e.colorHex7 = v;
         }, (e) -> {
            return e.colorHex7;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex8", Codec.STRING), (e, v) -> {
            e.colorHex8 = v;
         }, (e) -> {
            return e.colorHex8;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex9", Codec.STRING), (e, v) -> {
            e.colorHex9 = v;
         }, (e) -> {
            return e.colorHex9;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex10", Codec.STRING), (e, v) -> {
            e.colorHex10 = v;
         }, (e) -> {
            return e.colorHex10;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex11", Codec.STRING), (e, v) -> {
            e.colorHex11 = v;
         }, (e) -> {
            return e.colorHex11;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@ColorHex12", Codec.STRING), (e, v) -> {
            e.colorHex12 = v;
         }, (e) -> {
            return e.colorHex12;
         }).add();
         builder = (BuilderCodec.Builder<ScoreboardEditorPage.EditorEventData>)builder.append(new KeyedCodec("@TitleColorHex", Codec.STRING), (e, v) -> {
            e.titleColorHex = v;
         }, (e) -> {
            return e.titleColorHex;
         }).add();
         CODEC = builder.build();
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

   private static record EditorSubmission(String title, List<String> lines, int offsetRight, int offsetTop) {
      private EditorSubmission(String title, List<String> lines, int offsetRight, int offsetTop) {
         this.title = title;
         this.lines = lines;
         this.offsetRight = offsetRight;
         this.offsetTop = offsetTop;
      }

      public String title() {
         return this.title;
      }

      public List<String> lines() {
         return this.lines;
      }

      public int offsetRight() {
         return this.offsetRight;
      }

      public int offsetTop() {
         return this.offsetTop;
      }
   }
}
