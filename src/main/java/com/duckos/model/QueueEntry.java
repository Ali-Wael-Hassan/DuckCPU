package com.duckos.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class QueueEntry {

  private final StringProperty pid = new SimpleStringProperty(this, "pid", "Ø");
  private final StringProperty badge = new SimpleStringProperty(this, "badge", "In Slice");
  private final StringProperty detail = new SimpleStringProperty(this, "detail", "Empty slot");
  private final StringProperty colorKey = new SimpleStringProperty(this, "colorKey", "OUTLINE");
  private final DoubleProperty progress = new SimpleDoubleProperty(this, "progress", 0);

  public QueueEntry(String pid, String badge, String detail, String colorKey, double progress) {
    this.pid.set(pid);
    this.badge.set(badge);
    this.detail.set(detail);
    this.colorKey.set(colorKey);
    this.progress.set(Math.max(0, Math.min(1, progress)));
  }

  public String getPid() {
    return pid.get();
  }

  public StringProperty pidProperty() {
    return pid;
  }

  public String getBadge() {
    return badge.get();
  }

  public StringProperty badgeProperty() {
    return badge;
  }

  public String getDetail() {
    return detail.get();
  }

  public StringProperty detailProperty() {
    return detail;
  }

  public String getColorKey() {
    return colorKey.get();
  }

  public StringProperty colorKeyProperty() {
    return colorKey;
  }

  public double getProgress() {
    return progress.get();
  }

  public DoubleProperty progressProperty() {
    return progress;
  }
}
