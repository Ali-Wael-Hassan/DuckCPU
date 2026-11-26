package com.duckos.controllers.cockpit;

import com.duckos.data.ProcessControlBlock;
import com.duckos.data.QueueEntry;
import com.duckos.data.TimelineSegment;
import com.duckos.model.state.SimulationState;
import com.duckos.theme.ThemeManager;

import java.util.Comparator;
import java.util.List;

import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

// Role: Builds and updates cockpit visuals from simulation data.

/** Renders the cockpit timeline, legend, playhead, queue cards, and trade-off chart. */
final class CockpitRenderer {

  private static final double TICK_WIDTH = 64;
  private static final double BLOCK_GAP = 16;
  private static final double PLAYHEAD_HEIGHT = 48;
  private static final String GANTT_STYLE_PREFIX = "gantt-";
  private static final String LEGEND_STYLE_PREFIX = "legend-";
  private static final String ACCENT_STYLE = "accent";
  private static final String CS_LABEL = "●  CS Overhead";
  private static final String CS_COLOR_KEY = "ERROR";

  private final SimulationState state;

  // Role: Initialize CockpitRenderer.
  CockpitRenderer(SimulationState state) {
    // Stage 1: Prepare state.
    this.state = state;
  }

  // Role: Draw the time ruler above the Gantt chart.
  void renderRuler(HBox timeRuler, StackPane ganttContainer) {
    // Stage 1: Clear previous output.
    if (timeRuler == null) {
      return;
    }
    // keep ruler and blocks on the same expanding width
    int span = Math.max(1, state.getTimelineSpan());
    double timelineWidth = TICK_WIDTH * span;
    configureWidths(timeRuler, ganttContainer, timelineWidth);
    timeRuler.getChildren().clear();
    for (int tick = 0; tick < span; tick++) {
      Label label = new Label(String.format("%02d", tick));
      configureTickWidth(label);
      if (tick == state.getTick()) {
        label.getStyleClass().add(ACCENT_STYLE);
      }
      timeRuler.getChildren().add(label);
    }
  }

  // Role: Draw the Gantt legend from color keys.
  void renderLegend(HBox legendItems) {
    // Stage 1: Clear previous output.
    if (legendItems == null) {
      return;
    }
    // legend follows the process list
    legendItems.getChildren().clear();
    for (ProcessControlBlock process : state.getProcesses()) {
      legendItems.getChildren().add(legendEntry(
          "●  " + process.getPid() + " (" + process.getType().getLabel() + ")",
          process.getColorKey()));
    }
    legendItems.getChildren().add(legendEntry(CS_LABEL, CS_COLOR_KEY));
  }

  // Role: Draw timeline blocks from compressed segments.
  void renderTimeline(HBox ganttBlocks, StackPane ganttContainer, Region playhead) {
    // Stage 1: Clear old blocks.
    if (ganttBlocks == null) {
      return;
    }
    ganttBlocks.getChildren().clear();
    ganttBlocks.setSpacing(BLOCK_GAP);
    List<TimelineSegment> segments = state.getTimelineSegments().stream()
        .sorted(Comparator.comparingInt(TimelineSegment::getStart))
        .toList();
    int span = state.getTimelineSpan();
    for (TimelineSegment segment : segments) {
      span = Math.max(span, segment.getEnd());
    }
    span = Math.max(1, span);
    double timelineWidth = TICK_WIDTH * span;
    configureWidths(ganttBlocks, ganttContainer, timelineWidth);
    if (ganttContainer != null) {
      StackPane.setAlignment(ganttBlocks, Pos.CENTER_LEFT);
    }

    // HBox narrows each cell by the gap; translation keeps segment starts on ruler ticks
    int cursor = 0;
    for (TimelineSegment segment : segments) {
      int start = Math.max(0, segment.getStart());
      int end = Math.min(span, segment.getEnd());
      if (end <= start) {
        continue;
      }
      double width = Math.max(1, TICK_WIDTH * (end - start) - BLOCK_GAP);
      double offset = TICK_WIDTH * Math.max(0, start - cursor);
      Region block = new Region();
      block.getStyleClass().addAll("gantt-block",
          GANTT_STYLE_PREFIX + segment.getColorKey().toLowerCase());

      VBox content = new VBox(2);
      content.setAlignment(Pos.CENTER_LEFT);
      Label label = new Label(segment.getLabel());
      label.getStyleClass().add("gantt-label");
      content.getChildren().add(label);

      StackPane cell = new StackPane(block, content);
      StackPane.setAlignment(content, Pos.CENTER_LEFT);
      cell.setTranslateX(offset);
      cell.setMinWidth(width);
      cell.setPrefWidth(width);
      ganttBlocks.getChildren().add(cell);
      cursor = Math.max(cursor, end);
    }
    updatePlayhead(playhead, ganttContainer);
  }

  // Role: Move the playhead to the current tick.
  void updatePlayhead(Region playhead, StackPane ganttContainer) {
    // Stage 1: Read current state.
    if (playhead == null || ganttContainer == null) {
      return;
    }
    StackPane.setAlignment(playhead, Pos.CENTER_LEFT);
    playhead.setPrefHeight(PLAYHEAD_HEIGHT);
    playhead.setTranslateX(playheadX(state.getTick()));
    playhead.setVisible(state.getTick() <= state.getTimelineSpan());
  }

  // Role: Convert a tick number into a horizontal pixel offset.
  double playheadX(int value) {
    // Stage 1: Prepare state.
    return TICK_WIDTH * value;
  }

  // Role: Render Tier 1 and Tier 2 queue cards.
  void renderQueueCards(VBox tier1Items, VBox tier2Items) {
    // Stage 1: Clear previous output.
    if (tier1Items == null || tier2Items == null) {
      return;
    }
    tier1Items.getChildren().setAll(
        state.getTier1Entries().stream().map(this::createQueueCard).toList());
    tier2Items.getChildren().setAll(
        state.getTier2Entries().stream().map(this::createQueueCard).toList());
  }

  // Role: Draw the turnaround-versus-waiting tradeoff chart.
  void drawTradeoffChart(Canvas tradeoffCanvas) {
    // Stage 1: Prepare state.
    if (tradeoffCanvas == null || tradeoffCanvas.getWidth() <= 1) {
      return;
    }
    ThemeManager theme = ThemeManager.getInstance();
    double width = tradeoffCanvas.getWidth();
    double height = tradeoffCanvas.getHeight();
    GraphicsContext gc = tradeoffCanvas.getGraphicsContext2D();
    gc.clearRect(0, 0, width, height);

    gc.setFill(theme.paint("PRIMARY"));
    gc.setGlobalAlpha(0.08);
    gc.fillRect(width * 0.36, 4, width * 0.12, height - 8);
    gc.setGlobalAlpha(1);

    gc.setStroke(theme.paint("PRIMARY"));
    gc.setLineWidth(1);
    gc.strokeLine(width * 0.42, 4, width * 0.42, height - 4);

    gc.setStroke(theme.paint("ERROR"));
    gc.setLineWidth(2);
    gc.beginPath();
    gc.moveTo(6, height * 0.15);
    gc.quadraticCurveTo(width * 0.25, height * 0.88, width * 0.48, height * 0.92);
    gc.quadraticCurveTo(width * 0.75, height * 0.95, width - 6, height * 0.96);
    gc.stroke();

    gc.setStroke(theme.paint("PRIMARY"));
    gc.beginPath();
    gc.moveTo(6, height * 0.88);
    gc.quadraticCurveTo(width * 0.22, height * 0.3, width * 0.48, height * 0.28);
    gc.quadraticCurveTo(width * 0.72, height * 0.26, width - 6, height * 0.7);
    gc.stroke();

    gc.setFill(theme.paint("PRIMARY"));
    gc.fillOval(width * 0.42 - 4, height * 0.28 - 4, 8, 8);
    gc.setFill(theme.paint("ERROR"));
    gc.fillOval(width * 0.42 - 4, height * 0.92 - 4, 8, 8);
  }

  // Role: Size the timeline strip and its container.
  private void configureWidths(Region strip, StackPane container, double timelineWidth) {
    // Stage 1: Prepare state.
    strip.setMinWidth(timelineWidth);
    strip.setPrefWidth(timelineWidth);
    strip.setMaxWidth(timelineWidth);
    if (container != null) {
      container.setMinWidth(timelineWidth);
      container.setPrefWidth(timelineWidth);
      container.setMaxWidth(timelineWidth);
    }
  }

  // Role: Size one ruler label to the tick width.
  private void configureTickWidth(Label label) {
    // Stage 1: Prepare state.
    label.setMinWidth(TICK_WIDTH);
    label.setPrefWidth(TICK_WIDTH);
    label.setMaxWidth(TICK_WIDTH);
    label.setAlignment(Pos.CENTER);
  }

  // Role: Create one legend label with its color class.
  private Label legendEntry(String text, String colorKey) {
    // Stage 1: Prepare state.
    Label label = new Label(text);
    label.getStyleClass().add(LEGEND_STYLE_PREFIX + colorKey.toLowerCase());
    return label;
  }

  // Role: Create one queue card visual.
  private VBox createQueueCard(QueueEntry entry) {
    // Stage 1: Prepare state.
    VBox card = new VBox(6);
    card.getStyleClass().add("queue-card");

    HBox header = new HBox(8);
    header.setAlignment(Pos.CENTER_LEFT);
    Label pid = new Label(entry.getPid());
    pid.getStyleClass().addAll("queue-pid", "text-" + entry.getColorKey().toLowerCase());
    Label badge = new Label(entry.getBadge());
    badge.getStyleClass().add("queue-badge");
    header.getChildren().addAll(pid, badge);

    ProgressBar progress = new ProgressBar(entry.getProgress());
    progress.getStyleClass().add("mini-progress");
    progress.setStyle("-fx-accent: " + ThemeManager.getInstance().color(entry.getColorKey()) + ";");

    Label detail = new Label(entry.getDetail());
    detail.getStyleClass().add("queue-detail");
    card.getChildren().addAll(header, progress, detail);
    return card;
  }
}
