package com.duckos.data;

import com.duckos.enums.ProcessState;

import java.util.List;
import java.util.Map;

// Role: Immutable per-tick scheduler state used by views

/**
 * Immutable view of scheduler state at one discrete time step
 * Both schedulers emit one snapshot per tick, which is the source for the
 * heuristic demotion matrices and every view
 */
public record TickSnapshot(
    int tick,
    String kind,
    String runningPid,
    List<String> tier1Pids,
    List<String> tier2Pids,
    String demotedPid,
    String demotionReason,
    String decision,
    Map<String, Integer> effectivePriorities,
    Map<String, Integer> tier2Waits,
    Map<String, ProcessState> states) {

  public static TickSnapshot empty(int tick, String kind, String runningPid, String decision) {
    return new TickSnapshot(tick, kind, runningPid, List.of(), List.of(), "-", "-", decision,
        Map.of(), Map.of(), Map.of());
  }
}
