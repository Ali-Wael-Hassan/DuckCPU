package com.duckos.model;

import java.util.List;

/** Complete output of one scheduler run. */
public class SimulationResult {

  private final List<TimelineSegment> timeline;
  private final List<TickSnapshot> snapshots;
  private final List<DemotionMatrixRow> demotionMatrix;
  private final List<ProcessControlBlock> processes;
  private final int totalTicks;
  private final int contextSwitches;
  private final int contextSwitchTicks;
  private final double averageWaiting;
  private final double averageTurnaround;
  private final double averageResponse;

  public SimulationResult(List<TimelineSegment> timeline, List<TickSnapshot> snapshots,
      List<DemotionMatrixRow> demotionMatrix, List<ProcessControlBlock> processes, int totalTicks,
      int contextSwitches, int contextSwitchTicks, double averageWaiting, double averageTurnaround,
      double averageResponse) {
    this.timeline = List.copyOf(timeline);
    this.snapshots = List.copyOf(snapshots);
    this.demotionMatrix = List.copyOf(demotionMatrix);
    this.processes = List.copyOf(processes);
    this.totalTicks = totalTicks;
    this.contextSwitches = contextSwitches;
    this.contextSwitchTicks = contextSwitchTicks;
    this.averageWaiting = averageWaiting;
    this.averageTurnaround = averageTurnaround;
    this.averageResponse = averageResponse;
  }

  public List<TimelineSegment> timeline() {
    return timeline;
  }

  public List<TickSnapshot> snapshots() {
    return snapshots;
  }

  public List<DemotionMatrixRow> demotionMatrix() {
    return demotionMatrix;
  }

  public List<ProcessControlBlock> processes() {
    return processes;
  }

  public int totalTicks() {
    return totalTicks;
  }

  public int contextSwitches() {
    return contextSwitches;
  }

  public int contextSwitchTicks() {
    return contextSwitchTicks;
  }

  public double averageWaiting() {
    return averageWaiting;
  }

  public double averageTurnaround() {
    return averageTurnaround;
  }

  public double averageResponse() {
    return averageResponse;
  }
}
