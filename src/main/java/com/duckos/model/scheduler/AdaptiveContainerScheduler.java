package com.duckos.model.scheduler;

import com.duckos.model.ProcessControlBlock;
import com.duckos.model.ProcessState;
import com.duckos.model.ProcessTier;
import com.duckos.model.SimulationConfig;
import com.duckos.model.SimulationResult;
import com.duckos.model.TickSnapshot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Adaptive Container Scheduler.
 *
 * Tier 1 is a FIFO round-robin ring with a static quantum. A process that
 * consumes the entire
 * quantum without finishing is demoted to Tier 2, a non-preemptive priority
 * queue. Tier 2 dispatch
 * locks the core until that process completes. Aging continuously raises the
 * effective priority of
 * Tier 2 waiters: P_eff = P_base - floor(wait / k). Every change of executing
 * process pays the
 * context-switch penalty.
 */
public final class AdaptiveContainerScheduler extends Scheduler {

  public AdaptiveContainerScheduler(SimulationConfig config) {
    super(config);
  }

  @Override
  public SimulationResult simulate(List<ProcessControlBlock> specs) {
  }
}
