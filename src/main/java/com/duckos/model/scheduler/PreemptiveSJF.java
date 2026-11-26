package com.duckos.model.scheduler;

import com.duckos.data.ProcessControlBlock;
import com.duckos.enums.ProcessState;
import com.duckos.data.SimulationConfig;
import com.duckos.data.SimulationResult;
import com.duckos.data.TickSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Role: Runs shortest-remaining-time-first scheduling with preemption

public final class PreemptiveSJF extends Scheduler {

  // Role: Initialize PreemptiveSJF
  public PreemptiveSJF(SimulationConfig config) {
    // Stage 1: Prepare state
    super(config);
  }

  // Role: Run the scheduler and assemble the complete result
  @Override
  public SimulationResult simulate(List<ProcessControlBlock> specs) {
    // Stage 1: Prepare runtime state and collections
    List<ProcessControlBlock> runtime = runtimeCopies(specs);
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

    // Stage 2: Process each simulation tick
    while (pending > 0 && tick < limit) {
      for (ProcessControlBlock process : runtime) {
        if (process.getState() == ProcessState.NEW && process.getArrival() <= tick) {
          process.setState(ProcessState.READY_T1);
        }
        if (process.getState() == ProcessState.READY_T1) {
          process.setWaitTicks(process.getWaitTicks() + 1);
        }
      }

      if (switchTarget != null) {
        if (switchTicksLeft > 0) {
          slots.add(contextSwitchSlot(tick, switchFrom, switchTarget.getPid()));
          snapshots.add(
              snapshot(
                  tick,
                  KIND_CONTEXT_SWITCH,
                  KIND_CONTEXT_SWITCH,
                  runtime,
                  Map.of(),
                  Map.of(),
                  "-",
                  "-",
                  "Context switch " + switchFrom + " -> " + switchTarget.getPid()));
          switchTicksLeft--;
          tick++;
        }
        if (switchTicksLeft == 0) {
          running = switchTarget;
          switchTarget = null;
          running.setState(ProcessState.RUNNING_T1);
          lastExecuted = running;
        }
        continue;
      }

      ProcessControlBlock best = null;
      for (ProcessControlBlock process : runtime) {
        ProcessState state = process.getState();
        if ((state == ProcessState.READY_T1 || state == ProcessState.RUNNING_T1)
            && (best == null || precedes(process, best))) {
          best = process;
        }
      }

      if (running != null && best != running) {
        running.setState(ProcessState.READY_T1);
        running = null;
      }

      if (running == null && best != null) {
        if (lastExecuted != null && lastExecuted != best) {
          switchFrom = lastExecuted.getPid();
          switchTarget = best;
          contextSwitches++;
          switchTicksLeft = config.contextSwitch();
          continue;
        }
        running = best;
        running.setState(ProcessState.RUNNING_T1);
        lastExecuted = running;
      }

      if (running == null) {
        slots.add(idleSlot(tick));
        snapshots.add(TickSnapshot.empty(tick, KIND_IDLE, KIND_IDLE, "No ready process"));
        lastExecuted = null;
        tick++;
        continue;
      }

      if (running.getFirstRunTick() < 0) {
        running.setFirstRunTick(tick);
      }
      int remaining = running.getRemaining() - 1;
      running.setRemaining(remaining);
      slots.add(processSlot(tick, running, remaining));
      snapshots.add(
          snapshot(
              tick,
              KIND_PROCESS,
              running.getPid(),
              runtime,
              Map.of(),
              Map.of(),
              "—",
              "—",
              "Shortest remaining: " + running.getPid() + " (" + remaining + "τ left)"));
      lastExecuted = running;
      tick++;
      if (remaining == 0) {
        running.setFinishTick(tick);
        running.setState(ProcessState.DONE);
        running = null;
        pending--;
      }
    }

    // Stage 2: Process each simulation tick
    return finish(runtime, slots, snapshots, contextSwitches);
  }

  // Role: Break SJF ties by arrival then remaining burst then PID
  private static boolean precedes(ProcessControlBlock candidate, ProcessControlBlock incumbent) {
    // Stage 1: Prepare state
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
