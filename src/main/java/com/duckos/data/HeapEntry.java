package com.duckos.data;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

// Role: One Tier 2 heap node shown in the queue view

public class HeapEntry {

  private final StringProperty pid = new SimpleStringProperty(this, "pid", "P1");
  private final StringProperty role = new SimpleStringProperty(this, "role", "Heap[0] · Root Node");
  private final IntegerProperty basePriority = new SimpleIntegerProperty(this, "basePriority", 1);
  private final IntegerProperty wait = new SimpleIntegerProperty(this, "wait", 0);
  private final IntegerProperty effectivePriority = new SimpleIntegerProperty(this, "effectivePriority", 1);
  private final StringProperty colorKey = new SimpleStringProperty(this, "colorKey", "PRIMARY");

  // Role: Initialize HeapEntry
  public HeapEntry(String pid, String role, int basePriority, int wait, int effectivePriority,
      String colorKey) {
    // Stage 1: Prepare state
    this.pid.set(pid);
    this.role.set(role);
    this.basePriority.set(basePriority);
    this.wait.set(wait);
    this.effectivePriority.set(effectivePriority);
    this.colorKey.set(colorKey);
  }

  // Role: Return pid
  public String getPid() {
    // Stage 1: Read the stored value.
    return pid.get();
  }

  // Role: Expose pid as an observable property
  public StringProperty pidProperty() {
    // Stage 1: Expose the observable property
    return pid;
  }

  // Role: Return role
  public String getRole() {
    // Stage 1: Read the stored value
    return role.get();
  }

  // Role: Expose role as an observable property
  public StringProperty roleProperty() {
    // Stage 1: Expose the observable property
    return role;
  }

  // Role: Return base priority
  public int getBasePriority() {
    // Stage 1: Read the stored value
    return basePriority.get();
  }

  // Role: Expose base priority as an observable property
  public IntegerProperty basePriorityProperty() {
    // Stage 1: Expose the observable property
    return basePriority;
  }

  // Role: Return wait
  public int getWait() {
    // Stage 1: Read the stored value
    return wait.get();
  }

  // Role: Expose wait as an observable property
  public IntegerProperty waitProperty() {
    // Stage 1: Expose the observable property
    return wait;
  }

  // Role: Return effective priority
  public int getEffectivePriority() {
    // Stage 1: Read the stored value
    return effectivePriority.get();
  }

  // Role: Expose effective priority as an observable property
  public IntegerProperty effectivePriorityProperty() {
    // Stage 1: Expose the observable property
    return effectivePriority;
  }

  // Role: Return color key
  public String getColorKey() {
    // Stage 1: Read the stored value
    return colorKey.get();
  }

  // Role: Expose color key as an observable property
  public StringProperty colorKeyProperty() {
    // Stage 1: Expose the observable property
    return colorKey;
  }
}
