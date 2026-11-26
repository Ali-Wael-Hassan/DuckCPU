package com.duckos.model.state;

import java.util.List;
import java.util.Optional;

import com.duckos.data.SimulationResult;
import com.duckos.data.TickSnapshot;

// Role: Read-only helpers for querying simulation results by tick

/** Read-only lookups shared by the state projections. */
final class SimulationQueries {

  // Role: Initialize SimulationQueries
  private SimulationQueries() {
    // Stage 1: Prepare state.
  }

  // Role: Find the snapshot for a given tick
  static Optional<TickSnapshot> snapshotAt(SimulationResult result, int value) {
    // Stage 1: Prepare state.
    if (result == null || result.snapshots().isEmpty()) {
      return Optional.empty();
    }
    int index = Math.max(0, Math.min(value, result.snapshots().size() - 1));
    return Optional.of(result.snapshots().get(index));
  }

  // Role: Count consecutive context-switch ticks
  static int consecutiveCsTicks(SimulationResult result, int from) {
    // Stage 1: Prepare state
    if (result == null) {
      return 0;
    }
    int count = 0;
    for (int index = from; index < result.snapshots().size(); index++) {
      if (!"CS".equals(result.snapshots().get(index).kind())) {
        break;
      }
      count++;
    }
    return count;
  }

  // Role: Find the most recent running PID
  static String lastRunningPid(SimulationResult result, int from) {
    // Stage 1: Prepare state.
    for (int index = Math.min(from, result.snapshots().size() - 1); index >= 0; index--) {
      String pid = result.snapshots().get(index).runningPid();
      if (pid != null && !"CS".equals(pid) && !"IDLE".equals(pid)) {
        return pid;
      }
    }
    return "-";
  }

  // Role: Find the next running PID
  static String nextRunningPid(SimulationResult result, int from) {
    // Stage 1: Prepare state.
    for (int index = Math.max(0, from); index < result.snapshots().size(); index++) {
      TickSnapshot snapshot = result.snapshots().get(index);
      if ("PROCESS".equals(snapshot.kind())) {
        return snapshot.runningPid();
      }
    }
    return "-";
  }

  // Role: Join PIDs for display.
  static String joinPids(List<String> pids) {
    // Stage 1: Prepare state.
    return pids.isEmpty() ? "None" : String.join(" + ", pids);
  }

  // Role: Pad a tick number for display.
  static String pad(int value) {
    // Stage 1: Prepare state.
    return value < 10 ? "0" + value : Integer.toString(value);
  }
}
