package com.duckos.controllers.cockpit;

import com.duckos.model.state.SimulationState;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.scene.control.Spinner;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** Owns the playback ticker and tick animations for the cockpit. */
final class CockpitPlayback {

  private static final double BASE_TICK_MILLIS = 1000;
  private static final double MIN_MOTION_MILLIS = 80;
  private static final double MAX_MOTION_MILLIS = 260;
  private static final double MOTION_SPEED_FACTOR = 0.6;
  private static final double PULSE_FROM_OPACITY = 0.45;
  private static final double PULSE_FROM_Y = 6;

  private final SimulationState state;
  private final Spinner<Integer> speedInput;
  private final Region playhead;
  private final StackPane ganttContainer;
  private final VBox tier1Items;
  private final VBox tier2Items;
  private final CockpitRenderer renderer;

  private Timeline ticker;
  private Timeline playheadMotion;
  private ParallelTransition queuePulse;

  CockpitPlayback(SimulationState state, Spinner<Integer> speedInput, Region playhead,
      StackPane ganttContainer, VBox tier1Items, VBox tier2Items, CockpitRenderer renderer) {
    this.state = state;
    this.speedInput = speedInput;
    this.playhead = playhead;
    this.ganttContainer = ganttContainer;
    this.tier1Items = tier1Items;
    this.tier2Items = tier2Items;
    this.renderer = renderer;
    this.ticker = createTicker();
  }

  void setRunning(boolean running) {
    if (running) {
      ticker.play();
    } else {
      ticker.pause();
    }
  }

  void rebuildTicker() {
    boolean wasRunning = state.isRunning();
    if (ticker != null) {
      ticker.stop();
    }
    ticker = createTicker();
    if (wasRunning) {
      ticker.play();
    }
  }

  void animateTick(int from, int to) {
    if (playhead == null || ganttContainer == null) {
      return;
    }
    double startX = renderer.playheadX(from);
    double endX = renderer.playheadX(to);
    Duration motion = Duration.millis(Math.min(MAX_MOTION_MILLIS,
        Math.max(MIN_MOTION_MILLIS, BASE_TICK_MILLIS / currentSpeed() * MOTION_SPEED_FACTOR)));

    if (playheadMotion != null) {
      playheadMotion.stop();
    }
    playhead.setTranslateX(startX);
    playheadMotion = new Timeline(
        new KeyFrame(Duration.ZERO, new KeyValue(playhead.translateXProperty(), startX)),
        new KeyFrame(motion, new KeyValue(playhead.translateXProperty(), endX,
            Interpolator.EASE_BOTH)));
    playheadMotion.play();
    pulseQueueCards(motion);
  }

  void stopTickAnimations() {
    if (playheadMotion != null) {
      playheadMotion.stop();
      playheadMotion = null;
    }
    if (queuePulse != null) {
      queuePulse.stop();
      queuePulse = null;
    }
  }

  void dispose() {
    if (ticker != null) {
      ticker.stop();
    }
    stopTickAnimations();
  }

  private Timeline createTicker() {
    Timeline timeline = new Timeline(
        new KeyFrame(Duration.millis(BASE_TICK_MILLIS / currentSpeed()),
            event -> state.advanceTick()));
    timeline.setCycleCount(Animation.INDEFINITE);
    return timeline;
  }

  private int currentSpeed() {
    Integer speed = speedInput == null ? null : speedInput.getValue();
    return speed == null ? 1 : Math.max(1, speed);
  }

  private void pulseQueueCards(Duration motion) {
    if (queuePulse != null) {
      queuePulse.stop();
    }
    FadeTransition firstFade = new FadeTransition(motion, tier1Items);
    FadeTransition secondFade = new FadeTransition(motion, tier2Items);
    TranslateTransition firstLift = new TranslateTransition(motion, tier1Items);
    TranslateTransition secondLift = new TranslateTransition(motion, tier2Items);
    for (FadeTransition fade : new FadeTransition[] {firstFade, secondFade}) {
      fade.setFromValue(PULSE_FROM_OPACITY);
      fade.setToValue(1);
    }
    for (TranslateTransition lift : new TranslateTransition[] {firstLift, secondLift}) {
      lift.setFromY(PULSE_FROM_Y);
      lift.setToY(0);
    }
    queuePulse = new ParallelTransition(firstFade, secondFade, firstLift, secondLift);
    queuePulse.play();
  }
}
