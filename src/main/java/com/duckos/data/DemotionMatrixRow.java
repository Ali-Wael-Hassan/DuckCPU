package com.duckos.data;

import java.util.StringJoiner;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

// Role: One per-tick row in the demotion matrix table

/**
 * One row of the per-tick heuristic demotion matrix shown in the queue
 * architecture view
 */
public class DemotionMatrixRow {

  private final IntegerProperty tick;
  private final StringProperty running;
  private final StringProperty tier1Queue;
  private final StringProperty tier2Queue;
  private final StringProperty demoted;
  private final StringProperty aging;
  private final StringProperty decision;

  // Role: Initialize DemotionMatrixRow
  public DemotionMatrixRow(int tick, String running, String tier1Queue, String tier2Queue,
      String demoted, String aging, String decision) {
    // Stage 1: Prepare state
    this.tick = new SimpleIntegerProperty(this, "tick", tick);
    this.running = new SimpleStringProperty(this, "running", running);
    this.tier1Queue = new SimpleStringProperty(this, "tier1Queue", tier1Queue);
    this.tier2Queue = new SimpleStringProperty(this, "tier2Queue", tier2Queue);
    this.demoted = new SimpleStringProperty(this, "demoted", demoted);
    this.aging = new SimpleStringProperty(this, "aging", aging);
    this.decision = new SimpleStringProperty(this, "decision", decision);
  }

  // Role: Build a row from a tick snapshot
  public static DemotionMatrixRow from(TickSnapshot snapshot) {
    // Stage 1: Prepare state
    StringJoiner tier2QueueText = new StringJoiner(", ");
    StringBuilder agingText = new StringBuilder();
    for (String pid : snapshot.tier2Pids()) {
      int effectivePriority = snapshot.effectivePriorities().getOrDefault(pid, 0);
      int waitTicks = snapshot.tier2Waits().getOrDefault(pid, 0);
      tier2QueueText.add(pid + "(w" + waitTicks + "->P" + effectivePriority + ")");
      if (waitTicks > 0) {
        if (agingText.length() > 0) {
          agingText.append(" - ");
        }
        agingText.append(pid).append(" +").append(waitTicks).append("τ");
      }
    }
    return new DemotionMatrixRow(
        snapshot.tick(),
        snapshot.runningPid(),
        snapshot.tier1Pids().isEmpty() ? "-" : String.join(", ", snapshot.tier1Pids()),
        tier2QueueText.length() == 0 ? "-" : tier2QueueText.toString(),
        snapshot.demotedPid(),
        agingText.length() == 0 ? "-" : agingText.toString(),
        snapshot.decision());
  }

  // Role: Return tick
  public int getTick() {
    // Stage 1: Read the stored value
    return tick.get();
  }

  // Role: Expose tick as an observable property
  public IntegerProperty tickProperty() {
    // Stage 1: Expose the observable property
    return tick;
  }

  // Role: Return running
  public String getRunning() {
    // Stage 1: Read the stored value
    return running.get();
  }

  // Role: Expose running as an observable property
  public StringProperty runningProperty() {
    // Stage 1: Expose the observable property
    return running;
  }

  // Role: Return tier1 queue
  public String getTier1Queue() {
    // Stage 1: Read the stored value
    return tier1Queue.get();
  }

  // Role: Expose tier1 queue as an observable property
  public StringProperty tier1QueueProperty() {
    // Stage 1: Expose the observable property
    return tier1Queue;
  }

  // Role: Return tier2 queue
  public String getTier2Queue() {
    // Stage 1: Read the stored value.
    return tier2Queue.get();
  }

  // Role: Expose tier2 queue as an observable property
  public StringProperty tier2QueueProperty() {
    // Stage 1: Expose the observable property.
    return tier2Queue;
  }

  // Role: Return demoted
  public String getDemoted() {
    // Stage 1: Read the stored value
    return demoted.get();
  }

  // Role: Expose demoted as an observable property
  public StringProperty demotedProperty() {
    // Stage 1: Expose the observable property
    return demoted;
  }

  // Role: Return aging.
  public String getAging() {
    // Stage 1: Read the stored value
    return aging.get();
  }

  // Role: Expose aging as an observable property
  public StringProperty agingProperty() {
    // Stage 1: Expose the observable property
    return aging;
  }

  // Role: Return decision
  public String getDecision() {
    // Stage 1: Read the stored value
    return decision.get();
  }

  // Role: Expose decision as an observable property
  public StringProperty decisionProperty() {
    // Stage 1: Expose the observable property
    return decision;
  }
}
