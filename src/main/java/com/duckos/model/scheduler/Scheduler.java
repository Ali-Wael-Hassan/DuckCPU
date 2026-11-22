package com.duckos.model.scheduler;

import com.duckos.model.DemotionMatrixRow;
import com.duckos.model.ProcessControlBlock;
import com.duckos.model.ProcessState;
import com.duckos.model.ProcessTier;
import com.duckos.model.SimulationConfig;
import com.duckos.model.SimulationResult;
import com.duckos.model.TickSnapshot;
import com.duckos.model.TimelineSegment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Standalone scheduler contract. Implementations receive only a config and
 * process specs, then
 * return a complete result.
 */
public abstract class Scheduler {

  protected static final String KIND_PROCESS = "PROCESS";
  protected static final String KIND_CONTEXT_SWITCH = "CS";
  protected static final String KIND_IDLE = "IDLE";
  protected static final String COLOR_ERROR = "ERROR";
  protected static final String COLOR_SURFACE = "SURFACE";
  private static final String DETAIL_PREFIX = "arr ";

  protected final SimulationConfig config;

  protected Scheduler(SimulationConfig config) {
    this.config = config;
  }

  public abstract SimulationResult simulate(List<ProcessControlBlock> specs);

  protected record TickSlot(int tick, String kind, String pid, String detail, String colorKey) {
  }

  protected static TickSlot processSlot(int tick, ProcessControlBlock process, int remaining) {
    String detail = DETAIL_PREFIX + process.getArrival() + "τ · "
        + process.getType().getLabel() + " · rem " + remaining + "τ";
    return new TickSlot(tick, KIND_PROCESS, process.getPid(), detail, process.getColorKey());
  }

  protected static TickSlot contextSwitchSlot(int tick, String from, String to) {
    return new TickSlot(tick, KIND_CONTEXT_SWITCH, KIND_CONTEXT_SWITCH,
        "Switch " + from + " → " + to, COLOR_ERROR);
  }

  protected static TickSlot idleSlot(int tick) {
    return new TickSlot(tick, KIND_IDLE, KIND_IDLE, "No ready process", COLOR_SURFACE);
  }

  protected static List<ProcessControlBlock> runtimeCopies(List<ProcessControlBlock> specs) {
    List<ProcessControlBlock> copies = new ArrayList<>();
    for (ProcessControlBlock spec : specs) {
      ProcessControlBlock copy = spec.copy();
      copy.resetRuntime();
      copies.add(copy);
    }
    return copies;
  }

  protected static int safetyLimit(List<ProcessControlBlock> processes, SimulationConfig config) {
    int burstSum = processes.stream().mapToInt(ProcessControlBlock::getBurst).sum();
    int maxArrival = processes.stream().mapToInt(ProcessControlBlock::getArrival).max().orElse(0);
    return (burstSum + 1) * (config.contextSwitch() + config.quantum() + 2) + maxArrival + 64;
  }

  protected static Map<String, Integer> effectivePriorities(List<ProcessControlBlock> processes,
      int agingDivisor, int tick) {
    Map<String, Integer> values = new HashMap<>();
    for (ProcessControlBlock process : processes) {
      if (process.getTier() == ProcessTier.T2) {
        // Aging applies only while a process waits. Once Tier 2 locks the core, its
        // effective
        // weight is frozen so the running process never appears to keep gaining
        // priority.
        if (process.getState() == ProcessState.RUNNING_T2) {
          values.put(process.getPid(), process.getPriority());
          continue;
        }
        int wait = process.getTier2EntryTick() < 0 ? 0 : Math.max(0, tick - process.getTier2EntryTick());
        values.put(process.getPid(), process.getPriority() - wait / Math.max(1, agingDivisor));
      }
    }
    return values;
  }

  protected static TickSnapshot snapshot(int tick, String kind, String runningPid,
      List<ProcessControlBlock> runtime, Map<String, Integer> effective,
      Map<String, Integer> tier2Waits, String demoted, String reason, String decision) {
    List<String> tier1 = new ArrayList<>();
    List<String> tier2 = new ArrayList<>();
    Map<String, ProcessState> states = new HashMap<>();
    for (ProcessControlBlock process : runtime) {
      ProcessState state = process.getState();
      states.put(process.getPid(), state);
      if (state == ProcessState.READY_T1 || state == ProcessState.RUNNING_T1) {
        tier1.add(process.getPid());
      } else if (state == ProcessState.READY_T2 || state == ProcessState.RUNNING_T2) {
        tier2.add(process.getPid());
      }
    }
    return new TickSnapshot(tick, kind, runningPid, List.copyOf(tier1), List.copyOf(tier2),
        demoted, reason, decision, Map.copyOf(effective), Map.copyOf(tier2Waits),
        Map.copyOf(states));
  }

  protected SimulationResult finish(List<ProcessControlBlock> runtime, List<TickSlot> slots,
      List<TickSnapshot> snapshots, int contextSwitches) {
    List<TimelineSegment> timeline = compress(slots);
    List<DemotionMatrixRow> matrix = snapshots.stream().map(DemotionMatrixRow::from).toList();
    int csTicks = (int) slots.stream().filter(slot -> KIND_CONTEXT_SWITCH.equals(slot.kind())).count();

    double waiting = 0;
    double turnaround = 0;
    double response = 0;
    int completed = 0;
    for (ProcessControlBlock process : runtime) {
      if (process.getFinishTick() >= 0) {
        waiting += process.waitingTime();
        turnaround += process.turnaroundTime();
        response += process.responseTime();
        completed++;
      }
    }
    int divisor = Math.max(1, completed);
    return new SimulationResult(timeline, snapshots, matrix, runtime, slots.size(), contextSwitches,
        csTicks, waiting / divisor, turnaround / divisor, response / divisor);
  }

  private List<TimelineSegment> compress(List<TickSlot> slots) {
    List<TimelineSegment> result = new ArrayList<>();
    int index = 0;
    while (index < slots.size()) {
      TickSlot first = slots.get(index);
      int end = index + 1;
      while (end < slots.size() && slots.get(end).kind().equals(first.kind())
          && slots.get(end).pid().equals(first.pid())
          && slots.get(end).detail().equals(first.detail())) {
        end++;
      }
      result.add(new TimelineSegment(first.tick(), end - first.tick(), first.kind(), first.pid(),
          first.detail(), first.colorKey()));
      index = end;
    }
    return result;
  }
}
