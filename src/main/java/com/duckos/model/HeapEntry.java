package com.duckos.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class HeapEntry {

  private final StringProperty pid = new SimpleStringProperty(this, "pid", "P1");
  private final StringProperty role = new SimpleStringProperty(this, "role", "Heap[0] · Root Node");
  private final IntegerProperty basePriority = new SimpleIntegerProperty(this, "basePriority", 1);
  private final IntegerProperty wait = new SimpleIntegerProperty(this, "wait", 0);
  private final IntegerProperty effectivePriority = new SimpleIntegerProperty(this, "effectivePriority", 1);
  private final StringProperty colorKey = new SimpleStringProperty(this, "colorKey", "PRIMARY");

  public HeapEntry(String pid, String role, int basePriority, int wait, int effectivePriority,
      String colorKey) {
    this.pid.set(pid);
    this.role.set(role);
    this.basePriority.set(basePriority);
    this.wait.set(wait);
    this.effectivePriority.set(effectivePriority);
    this.colorKey.set(colorKey);
  }

  public String getPid() {
    return pid.get();
  }

  public StringProperty pidProperty() {
    return pid;
  }

  public String getRole() {
    return role.get();
  }

  public StringProperty roleProperty() {
    return role;
  }

  public int getBasePriority() {
    return basePriority.get();
  }

  public IntegerProperty basePriorityProperty() {
    return basePriority;
  }

  public int getWait() {
    return wait.get();
  }

  public IntegerProperty waitProperty() {
    return wait;
  }

  public int getEffectivePriority() {
    return effectivePriority.get();
  }

  public IntegerProperty effectivePriorityProperty() {
    return effectivePriority;
  }

  public String getColorKey() {
    return colorKey.get();
  }

  public StringProperty colorKeyProperty() {
    return colorKey;
  }
}
