package com.duckos.model.state;

import java.util.List;
import java.util.Optional;

import com.duckos.model.SimulationResult;
import com.duckos.model.TickSnapshot;

/** Read-only lookups shared by the state projections. */
final class SimulationQueries {

  private SimulationQueries() {
  }

  static Optional<TickSnapshot> snapshotAt(SimulationResult result, int value) {
    if (result == null || result.snapshots().isEmpty()) {
      return Optional.empty();
    }
    int index = Math.max(0, Math.min(value, result.snapshots().size() - 1));
    return Optional.of(result.snapshots().get(index));
  }

  static int consecutiveCsTicks(SimulationResult result, int from) {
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

  static String lastRunningPid(SimulationResult result, int from) {
    for (int index = Math.min(from, result.snapshots().size() - 1); index >= 0; index--) {
      String pid = result.snapshots().get(index).runningPid();
      if (pid != null && !"CS".equals(pid) && !"IDLE".equals(pid)) {
        return pid;
      }
    }
    return "—";
  }

  static String nextRunningPid(SimulationResult result, int from) {
    for (int index = Math.max(0, from); index < result.snapshots().size(); index++) {
      TickSnapshot snapshot = result.snapshots().get(index);
      if ("PROCESS".equals(snapshot.kind())) {
        return snapshot.runningPid();
      }
    }
    return "—";
  }

  static String joinPids(List<String> pids) {
    return pids.isEmpty() ? "None" : String.join(" + ", pids);
  }

  static String pad(int value) {
    return value < 10 ? "0" + value : Integer.toString(value);
  }
}
