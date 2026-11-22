package com.duckos.model;

import java.util.StringJoiner;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * One row of the per-tick heuristic demotion matrix shown in the queue
 * architecture view.
 */
public class DemotionMatrixRow {

  private final IntegerProperty tick;
  private final StringProperty running;
  private final StringProperty tier1Queue;
  private final StringProperty tier2Queue;
  private final StringProperty demoted;
  private final StringProperty aging;
  private final StringProperty decision;

  public DemotionMatrixRow(int tick, String running, String tier1Queue, String tier2Queue,
      String demoted, String aging, String decision) {
    this.tick = new SimpleIntegerProperty(this, "tick", tick);
    this.running = new SimpleStringProperty(this, "running", running);
    this.tier1Queue = new SimpleStringProperty(this, "tier1Queue", tier1Queue);
    this.tier2Queue = new SimpleStringProperty(this, "tier2Queue", tier2Queue);
    this.demoted = new SimpleStringProperty(this, "demoted", demoted);
    this.aging = new SimpleStringProperty(this, "aging", aging);
    this.decision = new SimpleStringProperty(this, "decision", decision);
  }

  public static DemotionMatrixRow from(TickSnapshot snapshot) {
    StringJoiner tier2 = new StringJoiner(", ");
    StringBuilder aging = new StringBuilder();
    for (String pid : snapshot.tier2Pids()) {
      int base = snapshot.effectivePriorities().getOrDefault(pid, 0);
      int wait = snapshot.tier2Waits().getOrDefault(pid, 0);
      tier2.add(pid + "(w" + wait + "→P" + base + ")");
      if (wait > 0) {
        if (aging.length() > 0) {
          aging.append(" · ");
        }
        aging.append(pid).append(" +").append(wait).append("τ");
      }
    }
    return new DemotionMatrixRow(
        snapshot.tick(),
        snapshot.runningPid(),
        snapshot.tier1Pids().isEmpty() ? "—" : String.join(", ", snapshot.tier1Pids()),
        tier2.length() == 0 ? "—" : tier2.toString(),
        snapshot.demotedPid(),
        aging.length() == 0 ? "—" : aging.toString(),
        snapshot.decision());
  }

  public int getTick() {
    return tick.get();
  }

  public IntegerProperty tickProperty() {
    return tick;
  }

  public String getRunning() {
    return running.get();
  }

  public StringProperty runningProperty() {
    return running;
  }

  public String getTier1Queue() {
    return tier1Queue.get();
  }

  public StringProperty tier1QueueProperty() {
    return tier1Queue;
  }

  public String getTier2Queue() {
    return tier2Queue.get();
  }

  public StringProperty tier2QueueProperty() {
    return tier2Queue;
  }

  public String getDemoted() {
    return demoted.get();
  }

  public StringProperty demotedProperty() {
    return demoted;
  }

  public String getAging() {
    return aging.get();
  }

  public StringProperty agingProperty() {
    return aging;
  }

  public String getDecision() {
    return decision.get();
  }

  public StringProperty decisionProperty() {
    return decision;
  }
}
