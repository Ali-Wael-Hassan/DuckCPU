package com.duckos.model.state;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.duckos.model.DemotionMatrixRow;
import com.duckos.model.HeapEntry;
import com.duckos.model.PcbRow;
import com.duckos.model.ProcessControlBlock;
import com.duckos.model.ProcessState;
import com.duckos.model.QueueEntry;
import com.duckos.model.SimulationResult;
import com.duckos.model.TelemetryRow;
import com.duckos.model.TickSnapshot;
import com.duckos.model.TimelineSegment;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/** Observable projections of the simulation result and current tick. */
final class SimulationViews {

  private final IntegerProperty timelineSpan = new SimpleIntegerProperty(this, "timelineSpan", 20);
  private final ObservableList<TimelineSegment> timelineSegments = FXCollections.observableArrayList();
  private final ObservableList<TelemetryRow> telemetryRows = FXCollections.observableArrayList();
  private final ObservableList<DemotionMatrixRow> demotionRows = FXCollections.observableArrayList();
  private final ObservableList<QueueEntry> ringSlots = FXCollections.observableArrayList();
  private final ObservableList<QueueEntry> tier1Entries = FXCollections.observableArrayList();
  private final ObservableList<QueueEntry> tier2Entries = FXCollections.observableArrayList();
  private final ObservableList<HeapEntry> heapEntries = FXCollections.observableArrayList();
  private final ObservableList<PcbRow> pcbRows = FXCollections.observableArrayList();

  void updateStatic(SimulationResult result, int maxTick) {
    timelineSegments.setAll(result.timeline());
    int total = result.totalTicks();
    if (total < maxTick) {
      timelineSegments.add(new TimelineSegment(total, maxTick - total, "FUTURE", "SCHEDULED",
          "T" + total + "–T" + maxTick, "SURFACE"));
    }
    timelineSpan.set(Math.max(maxTick, total));

    telemetryRows.setAll(result.processes().stream()
        .map(process -> new TelemetryRow(process.getPid(), process.getType().getLabel(),
            process.getArrival(), process.getBurst(), Math.max(0, process.getFinishTick()),
            Math.max(0, process.waitingTime()), Math.max(0, process.turnaroundTime()),
            Math.max(0, process.responseTime()), process.getColorKey()))
        .toList());
    demotionRows.setAll(result.demotionMatrix());
  }

  void updateTick(SimulationState state) {
    SimulationResult result = state.getResult();
    if (result == null) {
      return;
    }
    TickSnapshot snapshot = SimulationQueries.snapshotAt(result, state.getTick()).orElse(null);
    List<String> tier1 = snapshot == null ? List.of() : snapshot.tier1Pids();
    List<String> tier2 = snapshot == null ? List.of() : snapshot.tier2Pids();
    Map<String, ProcessControlBlock> pcbByPid = new HashMap<>();
    result.processes().forEach(process -> pcbByPid.put(process.getPid(), process));

    List<QueueEntry> ring = new ArrayList<>();
    for (int slot = 0; slot < 8; slot++) {
      if (slot < tier1.size()) {
        String pid = tier1.get(slot);
        ProcessControlBlock process = pcbByPid.get(pid);
        ring.add(new QueueEntry(pid, slot == 0 ? "Head" : "Ready", "Slot " + slot,
            process == null ? "PRIMARY" : process.getColorKey(), 1));
      } else {
        ring.add(new QueueEntry("Ø", "-", "Empty slot", "OUTLINE", 0));
      }
    }
    ringSlots.setAll(ring);

    List<QueueEntry> firstTier = new ArrayList<>();
    for (String pid : tier1) {
      ProcessControlBlock process = pcbByPid.get(pid);
      if (process == null) {
        continue;
      }
      int used = process.getSliceUsed();
      firstTier.add(new QueueEntry(pid, "Slice " + used + "/" + state.getQuantum() + "τ used",
          "Remaining Burst: " + process.getRemaining() + "τ", process.getColorKey(),
          used / (double) Math.max(1, state.getQuantum())));
    }
    if (firstTier.isEmpty()) {
      firstTier.add(new QueueEntry("Ø", "Idle", "No ready processes", "OUTLINE", 0));
    }
    tier1Entries.setAll(firstTier);

    List<QueueEntry> secondTier = new ArrayList<>();
    for (String pid : tier2) {
      ProcessControlBlock process = pcbByPid.get(pid);
      if (process == null) {
        continue;
      }
      int effective = snapshot.effectivePriorities().getOrDefault(pid, process.getPriority());
      int wait = snapshot.tier2Waits().getOrDefault(pid, 0);
      secondTier.add(new QueueEntry(pid, "Eff Prio: " + effective,
          "Wait: " + wait + "τ · Base: " + process.getPriority(), process.getColorKey(),
          Math.min(1, wait / (double) Math.max(1, state.getAgingDivisor()))));
    }
    if (secondTier.isEmpty()) {
      secondTier.add(new QueueEntry("Ø", "Idle", "No demoted processes", "OUTLINE", 0));
    }
    tier2Entries.setAll(secondTier);

    List<HeapEntry> heap = new ArrayList<>();
    List<String> ordered = new ArrayList<>(tier2);
    ordered.sort(Comparator.comparingInt(pid -> snapshot.effectivePriorities()
        .getOrDefault(pid, Integer.MAX_VALUE)));
    for (int index = 0; index < ordered.size(); index++) {
      String pid = ordered.get(index);
      ProcessControlBlock process = pcbByPid.get(pid);
      if (process == null) {
        continue;
      }
      int effective = snapshot.effectivePriorities().getOrDefault(pid, process.getPriority());
      heap.add(new HeapEntry(pid, index == 0 ? "Heap[0] · Root Node" : "Heap[" + index + "] · Child",
          process.getPriority(), snapshot.tier2Waits().getOrDefault(pid, 0), effective,
          process.getColorKey()));
    }
    heapEntries.setAll(heap);

    List<PcbRow> rows = new ArrayList<>();
    for (int index = 0; index < result.processes().size(); index++) {
      ProcessControlBlock process = result.processes().get(index);
      ProcessState processState = snapshot == null ? ProcessState.NEW
          : snapshot.states().getOrDefault(process.getPid(), ProcessState.NEW);
      int effective = snapshot == null
          ? process.getPriority()
          : snapshot.effectivePriorities().getOrDefault(process.getPid(), process.getPriority());
      rows.add(new PcbRow(process.getPid(), processState.name(),
          String.format("0x%08X", 0x00400000 + index * 0x1000),
          String.format("0x%08X", 0x7FFF0000 - index * 0x100), effective,
          snapshot == null ? 0 : snapshot.tier2Waits().getOrDefault(process.getPid(), 0),
          process.getColorKey()));
    }
    pcbRows.setAll(rows);
  }

  IntegerProperty timelineSpanProperty() {
    return timelineSpan;
  }

  ObservableList<TimelineSegment> timelineSegments() {
    return timelineSegments;
  }

  ObservableList<TelemetryRow> telemetryRows() {
    return telemetryRows;
  }

  ObservableList<DemotionMatrixRow> demotionRows() {
    return demotionRows;
  }

  ObservableList<QueueEntry> ringSlots() {
    return ringSlots;
  }

  ObservableList<QueueEntry> tier1Entries() {
    return tier1Entries;
  }

  ObservableList<QueueEntry> tier2Entries() {
    return tier2Entries;
  }

  ObservableList<HeapEntry> heapEntries() {
    return heapEntries;
  }

  ObservableList<PcbRow> pcbRows() {
    return pcbRows;
  }
}
