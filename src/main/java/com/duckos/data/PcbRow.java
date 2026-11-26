package com.duckos.data;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

// Role: One PCB table row with state, priority, and wait data

public class PcbRow {

  private final StringProperty pid = new SimpleStringProperty(this, "pid", "P1");
  private final StringProperty state = new SimpleStringProperty(this, "state", "READY_T1");
  private final StringProperty programCounter = new SimpleStringProperty(this, "programCounter", "0x00400000");
  private final StringProperty stackPointer = new SimpleStringProperty(this, "stackPointer", "0x7FFF0000");
  private final IntegerProperty effectivePriority = new SimpleIntegerProperty(this, "effectivePriority", 1);
  private final IntegerProperty waitTicks = new SimpleIntegerProperty(this, "waitTicks", 0);
  private final StringProperty colorKey = new SimpleStringProperty(this, "colorKey", "PRIMARY");

  // Role: Initialize PcbRow
  public PcbRow(String pid, String state, String programCounter, String stackPointer,
      int effectivePriority, int waitTicks, String colorKey) {
    // Stage 1: Prepare state
    this.pid.set(pid);
    this.state.set(state);
    this.programCounter.set(programCounter);
    this.stackPointer.set(stackPointer);
    this.effectivePriority.set(effectivePriority);
    this.waitTicks.set(waitTicks);
    this.colorKey.set(colorKey);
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

  // Role: Return state
  public String getState() {
    // Stage 1: Read the stored value
    return state.get();
  }

  // Role: Expose state as an observable property
  public StringProperty stateProperty() {
    // Stage 1: Expose the observable property
    return state;
  }

  // Role: Return program counter
  public String getProgramCounter() {
    // Stage 1: Read the stored value.
    return programCounter.get();
  }

  // Role: Expose program counter as an observable property
  public StringProperty programCounterProperty() {
    // Stage 1: Expose the observable property
    return programCounter;
  }

  // Role: Return stack pointer
  public String getStackPointer() {
    // Stage 1: Read the stored value
    return stackPointer.get();
  }

  // Role: Expose stack pointer as an observable property
  public StringProperty stackPointerProperty() {
    // Stage 1: Expose the observable property
    return stackPointer;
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

  // Role: Return wait ticks
  public int getWaitTicks() {
    // Stage 1: Read the stored value
    return waitTicks.get();
  }

  // Role: Expose wait ticks as an observable property
  public IntegerProperty waitTicksProperty() {
    // Stage 1: Expose the observable property
    return waitTicks;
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
