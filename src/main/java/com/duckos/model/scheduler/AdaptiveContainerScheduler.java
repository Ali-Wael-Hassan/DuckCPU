package com.duckos.model.scheduler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

import com.duckos.model.ProcessControlBlock;
import com.duckos.model.ProcessState;
import com.duckos.model.ProcessTier;
import com.duckos.model.SimulationConfig;
import com.duckos.model.SimulationResult;
import com.duckos.model.TickSnapshot;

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

  private static final String NONE = "—";

  public AdaptiveContainerScheduler(SimulationConfig config) {
    super(config);
  }

  @Override
  public SimulationResult simulate(List<ProcessControlBlock> specs) {
    List<ProcessControlBlock> runtime = runtimeCopies(specs);

    Queue<ProcessControlBlock> tier1 = new ArrayDeque<>();
    List<ProcessControlBlock> tier2 = new ArrayList<>();

    List<TickSlot> slots = new ArrayList<>();
    List<TickSnapshot> snapshots = new ArrayList<>();

    int pending = runtime.size();
    int contextSwitches = 0;
    int limit = safetyLimit(runtime, config);
    int tick = 0;

    ProcessControlBlock running = null;
    ProcessControlBlock lastExecuted = null;
    ProcessControlBlock switchTarget = null;

    String switchFrom = "";
    int switchTicksLeft = 0;
    int quantumLeft = 0;
    boolean runningTier2 = false;

    while (pending > 0 && tick < limit) {

      // 1. Admit newly arrived processes.
      for (ProcessControlBlock process : runtime) {
        if (process.getState() == ProcessState.NEW && process.getArrival() <= tick) {
          process.setState(ProcessState.READY_T1);
          tier1.add(process);
        }
      }

      // 2. Handle an ongoing context switch (CPU is busy, nobody makes progress).
      if (switchTarget != null) {
        if (switchTicksLeft > 0) {
          slots.add(contextSwitchSlot(tick, switchFrom, switchTarget.getPid()));
          snapshots.add(snap(tick, KIND_CONTEXT_SWITCH, KIND_CONTEXT_SWITCH, runtime, NONE, NONE,
              "Context switch " + switchFrom + " → " + switchTarget.getPid()));
          switchTicksLeft--;
          tick++;
        }

        if (switchTicksLeft == 0) {
          running = switchTarget;
          switchTarget = null;
          startRunning(running, runningTier2);
          if (!runningTier2) {
            quantumLeft = config.quantum();
          }
          lastExecuted = running;
        }
        continue;
      }

      // 3. Tier 2 cannot be preempted: run until completion.
      if (running != null && runningTier2) {
        executeTick(running, tick, slots, snapshots, runtime, NONE, NONE);
        tick++;

        if (running.getRemaining() == 0) {
          complete(running, tick);
          running = null;
          runningTier2 = false;
          pending--;
        }
        continue;
      }

      // 4. Tier 1: run one tick, then finish or demote when the quantum is spent.
      if (running != null) {
        boolean willDemote = running.getRemaining() > 1 && quantumLeft == 1;
        executeTick(running, tick, slots, snapshots, runtime,
            willDemote ? running.getPid() : NONE,
            willDemote ? "RR quantum exhausted" : NONE);

        quantumLeft--;
        tick++;

        if (running.getRemaining() == 0) {
          complete(running, tick);
          running = null;
          quantumLeft = 0;
          pending--;
        } else if (quantumLeft == 0) {
          running.setTier(ProcessTier.T2);
          running.setTier2EntryTick(tick);
          running.setDemotionTick(tick);
          running.setDemotionReason("RR quantum exhausted");
          running.setState(ProcessState.READY_T2);
          tier2.add(running);
          running = null;
        }
        continue;
      }

      // 5. Select the next process: Tier 1 first, then Tier 2 by aged priority.
      ProcessControlBlock best = null;
      if (!tier1.isEmpty()) {
        best = tier1.poll();
      } else if (!tier2.isEmpty()) {
        best = selectHighestPriority(tier2, tick);
      }

      // 6. CPU idle.
      if (best == null) {
        slots.add(idleSlot(tick));
        snapshots.add(TickSnapshot.empty(tick, KIND_IDLE, KIND_IDLE, "No ready process"));
        lastExecuted = null;
        tick++;
        continue;
      }

      // 7. Context switch if the executing process changes.
      boolean bestIsTier2 = best.getState() == ProcessState.READY_T2;
      if (lastExecuted != null && lastExecuted != best) {
        switchFrom = lastExecuted.getPid();
        switchTarget = best;
        runningTier2 = bestIsTier2;
        contextSwitches++;
        switchTicksLeft = config.contextSwitch();
        continue; // step 2 completes zero-length switches on the next iteration
      }

      // 8. Dispatch directly.
      running = best;
      runningTier2 = bestIsTier2;
      startRunning(running, runningTier2);
      if (!runningTier2) {
        quantumLeft = config.quantum();
      }
      lastExecuted = running;
    }

    return finish(runtime, slots, snapshots, contextSwitches);
  }

  // Picks the Tier 2 waiter with the lowest aged priority and removes it from the list.
  private ProcessControlBlock selectHighestPriority(List<ProcessControlBlock> tier2, int tick) {
    ProcessControlBlock best = null;
    int bestPriority = Integer.MAX_VALUE;

    for (ProcessControlBlock process : tier2) {
      int effective = agedPriority(process, tick);
      if (best == null || effective < bestPriority || (effective == bestPriority && isBefore(process, best))) {
        best = process;
        bestPriority = effective;
      }
    }

    tier2.remove(best);
    return best;
  }

  private int agedPriority(ProcessControlBlock process, int tick) {
    int wait = Math.max(0, tick - process.getTier2EntryTick());
    return process.getPriority() - wait / config.agingDivisor();
  }

  // Tie-break: earlier arrival first, then PID, so results are fully deterministic.
  private static boolean isBefore(ProcessControlBlock a, ProcessControlBlock b) {
    if (a.getArrival() != b.getArrival()) {
      return a.getArrival() < b.getArrival();
    }
    return a.getPid().compareTo(b.getPid()) < 0;
  }

  private static void startRunning(ProcessControlBlock process, boolean tier2) {
    process.setState(tier2 ? ProcessState.RUNNING_T2 : ProcessState.RUNNING_T1);
  }

  private static void complete(ProcessControlBlock process, int tick) {
    process.setFinishTick(tick);
    process.setState(ProcessState.DONE);
  }

  private void executeTick(ProcessControlBlock process, int tick, List<TickSlot> slots,
      List<TickSnapshot> snapshots, List<ProcessControlBlock> runtime, String demoted,
      String reason) {

    if (process.getFirstRunTick() < 0) {
      process.setFirstRunTick(tick);
    }

    int remaining = process.getRemaining() - 1;
    process.setRemaining(remaining);

    slots.add(processSlot(tick, process, remaining));
    snapshots.add(snap(tick, KIND_PROCESS, process.getPid(), runtime, demoted, reason,
        "Executing " + process.getPid() + " (" + remaining + "τ left)"));
  }

  // Snapshot with real effective priorities and Tier 2 wait times filled in. 
  private TickSnapshot snap(int tick, String kind, String runningPid,
      List<ProcessControlBlock> runtime, String demoted, String reason, String decision) {

    Map<String, Integer> waits = new HashMap<>();
    for (ProcessControlBlock process : runtime) {
      if (process.getState() == ProcessState.READY_T2) {
        waits.put(process.getPid(), Math.max(0, tick - process.getTier2EntryTick()));
      }
    }

    return snapshot(tick, kind, runningPid, runtime,
        effectivePriorities(runtime, config.agingDivisor(), tick), waits, demoted, reason,
        decision);
  }
}