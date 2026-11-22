package com.duckos.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class PcbRow {

  private final StringProperty pid = new SimpleStringProperty(this, "pid", "P1");
  private final StringProperty state = new SimpleStringProperty(this, "state", "READY_T1");
  private final StringProperty programCounter = new SimpleStringProperty(this, "programCounter", "0x00400000");
  private final StringProperty stackPointer = new SimpleStringProperty(this, "stackPointer", "0x7FFF0000");
  private final IntegerProperty effectivePriority = new SimpleIntegerProperty(this, "effectivePriority", 1);
  private final IntegerProperty waitTicks = new SimpleIntegerProperty(this, "waitTicks", 0);
  private final StringProperty colorKey = new SimpleStringProperty(this, "colorKey", "PRIMARY");

  public PcbRow(String pid, String state, String programCounter, String stackPointer,
      int effectivePriority, int waitTicks, String colorKey) {
    this.pid.set(pid);
    this.state.set(state);
    this.programCounter.set(programCounter);
    this.stackPointer.set(stackPointer);
    this.effectivePriority.set(effectivePriority);
    this.waitTicks.set(waitTicks);
    this.colorKey.set(colorKey);
  }

  public String getPid() {
    return pid.get();
  }

  public StringProperty pidProperty() {
    return pid;
  }

  public String getState() {
    return state.get();
  }

  public StringProperty stateProperty() {
    return state;
  }

  public String getProgramCounter() {
    return programCounter.get();
  }

  public StringProperty programCounterProperty() {
    return programCounter;
  }

  public String getStackPointer() {
    return stackPointer.get();
  }

  public StringProperty stackPointerProperty() {
    return stackPointer;
  }

  public int getEffectivePriority() {
    return effectivePriority.get();
  }

  public IntegerProperty effectivePriorityProperty() {
    return effectivePriority;
  }

  public int getWaitTicks() {
    return waitTicks.get();
  }

  public IntegerProperty waitTicksProperty() {
    return waitTicks;
  }

  public String getColorKey() {
    return colorKey.get();
  }

  public StringProperty colorKeyProperty() {
    return colorKey;
  }
}
