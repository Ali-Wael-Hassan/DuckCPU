package com.duckos.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Per-process effectiveness metrics displayed in the cockpit telemetry table.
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

  public TelemetryRow(String pid, String type, int arrival, int burst, int finish, int wait,
      int turnaround, int response, String colorKey) {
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

  public String getPid() {
    return pid.get();
  }

  public StringProperty pidProperty() {
    return pid;
  }

  public String getType() {
    return type.get();
  }

  public StringProperty typeProperty() {
    return type;
  }

  public int getArrival() {
    return arrival.get();
  }

  public IntegerProperty arrivalProperty() {
    return arrival;
  }

  public int getBurst() {
    return burst.get();
  }

  public IntegerProperty burstProperty() {
    return burst;
  }

  public String getFinish() {
    return finish.get();
  }

  public StringProperty finishProperty() {
    return finish;
  }

  public int getWait() {
    return wait.get();
  }

  public IntegerProperty waitProperty() {
    return wait;
  }

  public int getTurnaround() {
    return turnaround.get();
  }

  public IntegerProperty turnaroundProperty() {
    return turnaround;
  }

  public int getResponse() {
    return response.get();
  }

  public IntegerProperty responseProperty() {
    return response;
  }

  public String getColorKey() {
    return colorKey.get();
  }

  public StringProperty colorKeyProperty() {
    return colorKey;
  }
}
