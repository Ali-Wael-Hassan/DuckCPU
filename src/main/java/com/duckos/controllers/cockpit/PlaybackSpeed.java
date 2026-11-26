package com.duckos.controllers.cockpit;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.value.ObservableValue;

// Role: Maps the speed spinner value to a JavaFX animation rate

final class PlaybackSpeed {

  // Role: Initialize PlaybackSpeed
  private PlaybackSpeed() {
    // Stage 1: Prevent instantiation
  }

  // Role: Bind an animation rate to the speed value
  static DoubleBinding rateBinding(ObservableValue<Integer> speed) {
    // Stage 1: Follow the supplied speed property
    return Bindings.createDoubleBinding(() -> (double) normalize(speed.getValue()), speed);
  }

  // Role: Normalize a speed value for animation use
  static int normalize(Integer value) {
    // Stage 1: Reject null and non-positive values
    return value == null ? 1 : Math.max(1, value);
  }
}
