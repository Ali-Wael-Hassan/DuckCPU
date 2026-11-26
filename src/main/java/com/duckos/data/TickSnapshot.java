package com.duckos.data;

import com.duckos.enums.ProcessState;

import java.util.List;
import java.util.Map;

// Role: Immutable per-tick scheduler state used by views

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
    return new TickSnapshot(
        tick,
        kind,
        runningPid,
        List.of(),
        List.of(),
        "-",
        "-",
        decision,
        Map.of(),
        Map.of(),
        Map.of());
  }
}
