package com.duckos.model.scheduler;

import com.duckos.model.ProcessControlBlock;
import com.duckos.model.ProcessState;
import com.duckos.model.SimulationConfig;
import com.duckos.model.SimulationResult;
import com.duckos.model.TickSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Preemptive Shortest-Job First (shortest remaining time first).
 *
 * At every tick the process with the smallest remaining service time runs. A
 * newly arrived process
 * with a shorter remaining time preempts the current one. Every dispatch change
 * pays the configured
 * context-switch penalty before the next process executes.
 */
public final class PreemptiveSJF extends Scheduler {

  public PreemptiveSJF(SimulationConfig config) {
    super(config);
  }

  @Override
  public SimulationResult simulate(List<ProcessControlBlock> specs) {
  }

  private static boolean precedes(ProcessControlBlock candidate, ProcessControlBlock incumbent) {
    int candidateRemaining = candidate.getRemaining();
    int incumbentRemaining = incumbent.getRemaining();
    if (candidateRemaining != incumbentRemaining) {
      return candidateRemaining < incumbentRemaining;
    }
    if (candidate.getArrival() != incumbent.getArrival()) {
      return candidate.getArrival() < incumbent.getArrival();
    }
    return candidate.getPid().compareTo(incumbent.getPid()) < 0;
  }
}
