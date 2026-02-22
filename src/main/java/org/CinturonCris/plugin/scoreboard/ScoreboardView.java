package org.CinturonCris.plugin.scoreboard;

import java.util.List;

record ScoreboardView(String title, String titleColor, int offsetRight, int offsetTop, List<ScoreboardView.LineRender> lines, boolean dividerVisible) {
   ScoreboardView(String title, String titleColor, int offsetRight, int offsetTop, List<ScoreboardView.LineRender> lines, boolean dividerVisible) {
      this.title = title;
      this.titleColor = titleColor;
      this.offsetRight = offsetRight;
      this.offsetTop = offsetTop;
      this.lines = lines;
      this.dividerVisible = dividerVisible;
   }

   public String title() {
      return this.title;
   }

   public String titleColor() {
      return this.titleColor;
   }

   public int offsetRight() {
      return this.offsetRight;
   }

   public int offsetTop() {
      return this.offsetTop;
   }

   public List<ScoreboardView.LineRender> lines() {
      return this.lines;
   }

   public boolean dividerVisible() {
      return this.dividerVisible;
   }

   static record LineSegment(String text, String color) {
      LineSegment(String text, String color) {
         this.text = text;
         this.color = color;
      }

      public String text() {
         return this.text;
      }

      public String color() {
         return this.color;
      }
   }

   static record LineRender(List<ScoreboardView.LineSegment> segments, boolean bold) {
      LineRender(List<ScoreboardView.LineSegment> segments, boolean bold) {
         this.segments = segments;
         this.bold = bold;
      }

      public List<ScoreboardView.LineSegment> segments() {
         return this.segments;
      }

      public boolean bold() {
         return this.bold;
      }
   }
}
