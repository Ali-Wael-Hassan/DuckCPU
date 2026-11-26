package com.duckos.data;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

// Role: One queue card shown in the cockpit

public class QueueEntry {

  private final StringProperty pid = new SimpleStringProperty(this, "pid", "Ø");
  private final StringProperty badge = new SimpleStringProperty(this, "badge", "In Slice");
  private final StringProperty detail = new SimpleStringProperty(this, "detail", "Empty slot");
  private final StringProperty colorKey = new SimpleStringProperty(this, "colorKey", "OUTLINE");
  private final DoubleProperty progress = new SimpleDoubleProperty(this, "progress", 0);

  // Role: Initialize QueueEntry
  public QueueEntry(String pid, String badge, String detail, String colorKey, double progress) {
    // Stage 1: Prepare state
    this.pid.set(pid);
    this.badge.set(badge);
    this.detail.set(detail);
    this.colorKey.set(colorKey);
    this.progress.set(Math.max(0, Math.min(1, progress)));
  }

  // Role: Return pid
  public String getPid() {
    // Stage 1: Read the stored value
    return pid.get();
  }

  // Role: Expose pid as an observable property
  public StringProperty pidProperty() {
    // Stage 1: Expose the observable property
    return pid;
  }

  // Role: Return badge
  public String getBadge() {
    // Stage 1: Read the stored value
    return badge.get();
  }

  // Role: Expose badge as an observable property
  public StringProperty badgeProperty() {
    // Stage 1: Expose the observable property
    return badge;
  }

  // Role: Return detail
  public String getDetail() {
    // Stage 1: Read the stored value
    return detail.get();
  }

  // Role: Expose detail as an observable property
  public StringProperty detailProperty() {
    // Stage 1: Expose the observable property
    return detail;
  }

  // Role: Return color key
  public String getColorKey() {
    // Stage 1: Read the stored value.
    return colorKey.get();
  }

  // Role: Expose color key as an observable property
  public StringProperty colorKeyProperty() {
    // Stage 1: Expose the observable property
    return colorKey;
  }

  // Role: Return progress
  public double getProgress() {
    // Stage 1: Read the stored value
    return progress.get();
  }

  // Role: Expose progress as an observable property
  public DoubleProperty progressProperty() {
    // Stage 1: Expose the observable property
    return progress;
  }
}
