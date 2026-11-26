package com.duckos.data;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

// Role: One telemetry table row of final process metrics

/**
 * Per-process effectiveness metrics displayed in the cockpit telemetry table
 */
public class TelemetryRow {

  private final StringProperty pid = new SimpleStringProperty(this, "pid", "P1");
  private final StringProperty type = new SimpleStringProperty(this, "type", "CPU-Bound");
  private final IntegerProperty arrival = new SimpleIntegerProperty(this, "arrival", 0);
  private final IntegerProperty burst = new SimpleIntegerProperty(this, "burst", 0);
  private final StringProperty finish = new SimpleStringProperty(this, "finish", "0");
  private final IntegerProperty wait = new SimpleIntegerProperty(this, "wait", 0);
  private final IntegerProperty turnaround = new SimpleIntegerProperty(this, "turnaround", 0);
  private final IntegerProperty response = new SimpleIntegerProperty(this, "response", 0);
  private final StringProperty colorKey = new SimpleStringProperty(this, "colorKey", "PRIMARY");

  // Role: Initialize TelemetryRow
  public TelemetryRow(String pid, String type, int arrival, int burst, int finish, int wait,
      int turnaround, int response, String colorKey) {
    // Stage 1: Prepare state
    this.pid.set(pid);
    this.type.set(type);
    this.arrival.set(arrival);
    this.burst.set(burst);
    this.finish.set(finish + "τ");
    this.wait.set(wait);
    this.turnaround.set(turnaround);
    this.response.set(response);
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

  // Role: Return type
  public String getType() {
    // Stage 1: Read the stored value
    return type.get();
  }

  // Role: Expose type as an observable property
  public StringProperty typeProperty() {
    // Stage 1: Expose the observable property
    return type;
  }

  // Role: Return arrival
  public int getArrival() {
    // Stage 1: Read the stored value
    return arrival.get();
  }

  // Role: Expose arrival as an observable property
  public IntegerProperty arrivalProperty() {
    // Stage 1: Expose the observable property
    return arrival;
  }

  // Role: Return burst
  public int getBurst() {
    // Stage 1: Read the stored value
    return burst.get();
  }

  // Role: Expose burst as an observable property
  public IntegerProperty burstProperty() {
    // Stage 1: Expose the observable property
    return burst;
  }

  // Role: Return finish
  public String getFinish() {
    // Stage 1: Read the stored value
    return finish.get();
  }

  // Role: Expose finish as an observable property
  public StringProperty finishProperty() {
    // Stage 1: Expose the observable property
    return finish;
  }

  // Role: Return wait
  public int getWait() {
    // Stage 1: Read the stored value.
    return wait.get();
  }

  // Role: Expose wait as an observable property
  public IntegerProperty waitProperty() {
    // Stage 1: Expose the observable property.
    return wait;
  }

  // Role: Return turnaround
  public int getTurnaround() {
    // Stage 1: Read the stored value.
    return turnaround.get();
  }

  // Role: Expose turnaround as an observable property
  public IntegerProperty turnaroundProperty() {
    // Stage 1: Expose the observable property
    return turnaround;
  }

  // Role: Return response
  public int getResponse() {
    // Stage 1: Read the stored value
    return response.get();
  }

  // Role: Expose response as an observable property
  public IntegerProperty responseProperty() {
    // Stage 1: Expose the observable property
    return response;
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
