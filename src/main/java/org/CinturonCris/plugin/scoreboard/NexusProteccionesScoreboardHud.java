package org.CinturonCris.plugin.scoreboard;

import com.buuz135.mhud.MultipleHUD;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import java.util.List;

public final class NexusProteccionesScoreboardHud extends CustomUIHud {
   static final int MAX_LINES = 12;
   private static final int MAX_SEGMENTS = 25;
   private static final String DEFAULT_TEXT_COLOR = "#f6f8ff";
   private final NexusProteccionesScoreboardConfig config;
   private volatile ScoreboardView currentView;

   public NexusProteccionesScoreboardHud(PlayerRef ref, NexusProteccionesScoreboardConfig config) {
      super(ref);
      this.config = config;
   }

   protected void build(UICommandBuilder builder) {
      this.writeHud(builder, this.currentView);
   }

   void refresh(Player player, PlayerRef ref, ScoreboardView view) {
      this.currentView = view;
      MultipleHUD.getInstance().setCustomHud(player, ref, "CinturonCrisOneblock", this);
   }

   void hideHud() {
      UICommandBuilder builder = new UICommandBuilder();
      builder.append("Pages/Scoreboard.ui");
      builder.set("#BoardRoot.Visible", false);
      this.update(true, builder);
   }

   private void writeHud(UICommandBuilder builder, ScoreboardView view) {
      builder.append("Pages/Scoreboard.ui");
      if (view == null) {
         builder.set("#BoardRoot.Visible", false);
      } else {
         builder.set("#BoardRoot.Visible", true);
         builder.set("#Divider.Visible", view.dividerVisible());
         builder.set("#BoardTitle.Text", view.title());

         if (view.titleColor() != null && !view.titleColor().isEmpty()) {
            builder.set("#BoardTitle.Style.TextColor", view.titleColor());
         } else {
            builder.set("#BoardTitle.Style.TextColor", "#f6f8ff");
         }

         int maxVisible = Math.min(12, this.config.maxLines());

         for(int i = 0; i < 12; ++i) {
            String baseId = "#Line" + (i + 1);
            String rowSelector = baseId + "Row.Visible";
            if (view.lines() != null && i < maxVisible && i < view.lines().size()) {
               ScoreboardView.LineRender render = (ScoreboardView.LineRender)view.lines().get(i);
               builder.set(rowSelector, true);
               List<ScoreboardView.LineSegment> segments = render.segments();

               for(int segmentIndex = 0; segmentIndex < 25; ++segmentIndex) {
                  String segmentId = segmentIndex == 0 ? baseId : baseId + "Segment" + (segmentIndex + 1);
                  String textSelector = segmentId + ".Text";
                  String colorSelector = segmentId + ".Style.TextColor";
                  String boldSelector = segmentId + ".Style.RenderBold";
                  String visibleSelector = segmentId + ".Visible";
                  if (segmentIndex >= segments.size()) {
                     builder.set(textSelector, "");
                     builder.set(colorSelector, "#f6f8ff");
                     builder.set(boldSelector, false);
                     builder.set(visibleSelector, false);
                  } else {
                     ScoreboardView.LineSegment segment = (ScoreboardView.LineSegment)segments.get(segmentIndex);
                     String color = segment.color();
                     if (color == null || color.isEmpty()) {
                        color = "#f6f8ff";
                     }

                     builder.set(textSelector, segment.text());
                     builder.set(colorSelector, color);
                     builder.set(boldSelector, render.bold());
                     builder.set(visibleSelector, !segment.text().isEmpty());
                  }
               }
            } else {
               builder.set(rowSelector, false);

               for(int segmentIndex = 0; segmentIndex < 25; ++segmentIndex) {
                  String segmentId = segmentIndex == 0 ? baseId : baseId + "Segment" + (segmentIndex + 1);
                  builder.set(segmentId + ".Text", "");
                  builder.set(segmentId + ".Style.TextColor", "#f6f8ff");
                  builder.set(segmentId + ".Style.RenderBold", false);
                  builder.set(segmentId + ".Visible", false);
               }
            }
         }

      }
   }
}
