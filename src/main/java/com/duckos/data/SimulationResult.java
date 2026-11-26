package com.duckos.data;

import java.util.List;

// Role: Bundles scheduler outputs and aggregate metrics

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

  // Role: Initialize SimulationResult
  public SimulationResult(List<TimelineSegment> timeline, List<TickSnapshot> snapshots,
      List<DemotionMatrixRow> demotionMatrix, List<ProcessControlBlock> processes, int totalTicks,
      int contextSwitches, int contextSwitchTicks, double averageWaiting, double averageTurnaround,
      double averageResponse) {
    // Stage 1: Prepare state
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

  // Role: Return the timeline
  public List<TimelineSegment> timeline() {
    // Stage 1: Prepare state
    return timeline;
  }

  // Role: Return the tick snapshots
  public List<TickSnapshot> snapshots() {
    // Stage 1: Prepare state
    return snapshots;
  }

  // Role: Return the demotion matrix
  public List<DemotionMatrixRow> demotionMatrix() {
    // Stage 1: Prepare state
    return demotionMatrix;
  }

  // Role: Return the process list
  public List<ProcessControlBlock> processes() {
    // Stage 1: Prepare state
    return processes;
  }

  // Role: Return the total tick count
  public int totalTicks() {
    // Stage 1: Prepare state
    return totalTicks;
  }

  // Role: Return the context-switch count
  public int contextSwitches() {
    // Stage 1: Prepare state
    return contextSwitches;
  }

  // Role: Return the context-switch tick count
  public int contextSwitchTicks() {
    // Stage 1: Prepare state
    return contextSwitchTicks;
  }

  // Role: Return average waiting time
  public double averageWaiting() {
    // Stage 1: Prepare state
    return averageWaiting;
  }

  // Role: Return average turnaround time
  public double averageTurnaround() {
    // Stage 1: Prepare state
    return averageTurnaround;
  }

  // Role: Return average response time
  public double averageResponse() {
    // Stage 1: Prepare state
    return averageResponse;
  }
}
