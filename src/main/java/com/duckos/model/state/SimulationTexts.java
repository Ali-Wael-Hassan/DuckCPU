package com.duckos.model.state;

import java.util.List;

import com.duckos.model.Algorithm;
import com.duckos.model.ProcessState;
import com.duckos.model.SimulationResult;
import com.duckos.model.TickSnapshot;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Observable labels derived from simulation configuration, result, and current
 * tick.
 */
final class SimulationTexts {

  private final StringProperty clockText = new SimpleStringProperty(this, "clockText", "T = 11");
  private final StringProperty shellClockText = new SimpleStringProperty(this, "shellClockText", "0011 ns");
  private final StringProperty algorithmText = new SimpleStringProperty(this, "algorithmText", "ACS Adaptive (Q=3τ)");
  private final StringProperty paramBadgeText = new SimpleStringProperty(this, "paramBadgeText",
      "Q = 3τ · CS = 1τ · Aging = ⌊Wait/4⌋");
  private final StringProperty formulaText = new SimpleStringProperty(this, "formulaText", "⌊Wait / 4⌋ Boost");
  private final StringProperty workloadText = new SimpleStringProperty(this, "workloadText", "TC-02 (CS=1, Active)");
  private final StringProperty maxTickText = new SimpleStringProperty(this, "maxTickText", "/ 20 τ");
  private final StringProperty throughputText = new SimpleStringProperty(this, "throughputText",
      "Throughput: 0.00 tasks/τ");
  private final StringProperty avgTurnaroundText = new SimpleStringProperty(this, "avgTurnaroundText", "0.00τ");
  private final StringProperty avgWaitingText = new SimpleStringProperty(this, "avgWaitingText", "0.00τ");
  private final StringProperty avgResponseText = new SimpleStringProperty(this, "avgResponseText", "0.00τ");
  private final StringProperty csCostText = new SimpleStringProperty(this, "csCostText", "0τ");
  private final StringProperty csCostDetailText = new SimpleStringProperty(this, "csCostDetailText", "0% of timeline");
  private final StringProperty telemetryCountText = new SimpleStringProperty(this, "telemetryCountText",
      "N=3 Registered");
  private final StringProperty avgTurnaroundNoteText = new SimpleStringProperty(this, "avgTurnaroundNoteText",
      "full run");
  private final StringProperty avgWaitingNoteText = new SimpleStringProperty(this, "avgWaitingNoteText", "CS=1τ");
  private final StringProperty avgResponseNoteText = new SimpleStringProperty(this, "avgResponseNoteText",
      "first dispatch");
  private final StringProperty activeTitleText = new SimpleStringProperty(this, "activeTitleText", "Idle / Scheduled");
  private final StringProperty activeStatusText = new SimpleStringProperty(this, "activeStatusText", "IDLE");
  private final StringProperty activeDetailText = new SimpleStringProperty(this, "activeDetailText",
      "No active process");
  private final StringProperty csRemainingText = new SimpleStringProperty(this, "csRemainingText", "0.0 τ remaining");
  private final StringProperty tier1SummaryText = new SimpleStringProperty(this, "tier1SummaryText",
      "Round Robin (Q = 3τ)");
  private final StringProperty tier2SummaryText = new SimpleStringProperty(this, "tier2SummaryText",
      "Priority + Dynamic Aging");
  private final StringProperty demotionText = new SimpleStringProperty(this, "demotionText",
      "Processes consuming a full 3τ slice demote to Tier 2.");
  private final StringProperty executionLockText = new SimpleStringProperty(this, "executionLockText", "P1 : LOCKED");
  private final StringProperty ringSaturationText = new SimpleStringProperty(this, "ringSaturationText", "3/8 Slots");
  private final StringProperty sliceRegisterText = new SimpleStringProperty(this, "sliceRegisterText", "EXPIRED (0τ)");
  private final StringProperty agingDecayText = new SimpleStringProperty(this, "agingDecayText", "-0.25 / tick");
  private final StringProperty ringHeadText = new SimpleStringProperty(this, "ringHeadText", "0x00 (Slot 0)");
  private final StringProperty ringTailText = new SimpleStringProperty(this, "ringTailText", "0x02 (Slot 2)");
  private final StringProperty ringCapacityText = new SimpleStringProperty(this, "ringCapacityText", "8 Slots / 64B");
  private final StringProperty watchdogText = new SimpleStringProperty(this, "watchdogText", "T=11 (EXPIRED)");
  private final StringProperty nextPopText = new SimpleStringProperty(this, "nextPopText", "Head @ 0x00");
  private final StringProperty nextAppendText = new SimpleStringProperty(this, "nextAppendText", "Tail @ 0x02");
  private final StringProperty demotionProcessesText = new SimpleStringProperty(this, "demotionProcessesText",
      "P1 + P3");
  private final StringProperty demotionReasonText = new SimpleStringProperty(this, "demotionReasonText",
      "Exhausted Quantum (3τ elapsed)");
  private final StringProperty heapFormulaText = new SimpleStringProperty(this, "heapFormulaText",
      "Priority_effective(t) = Priority_base - ⌊Wait_time / 4⌋");
  private final StringProperty dispatchLockText = new SimpleStringProperty(this, "dispatchLockText", "ACTIVE");
  private final StringProperty optimalQText = new SimpleStringProperty(this, "optimalQText", "Optimal: Q=3.2τ");
  private final StringProperty selectedQText = new SimpleStringProperty(this, "selectedQText", "Selected: Q = 3τ");

  void updateMetrics(SimulationState state) {
    SimulationResult result = state.getResult();
    if (result == null) {
      return;
    }
    avgTurnaroundText.set(String.format("%.2fτ", result.averageTurnaround()));
    avgWaitingText.set(String.format("%.2fτ", result.averageWaiting()));
    avgResponseText.set(String.format("%.2fτ", result.averageResponse()));
    csCostText.set(result.contextSwitchTicks() + "τ");
    int span = Math.max(1, result.totalTicks());
    csCostDetailText.set(String.format("%.0f%% of timeline",
        100.0 * result.contextSwitchTicks() / span));
    telemetryCountText.set("N=" + result.processes().size() + " Registered");
    avgTurnaroundNoteText.set(result.processes().size() + " tasks");
    avgWaitingNoteText.set("CS=" + state.getContextSwitch() + "τ");
    avgResponseNoteText.set("first dispatch");
    throughputText.set(String.format("Throughput: %.2f tasks/τ",
        result.processes().size() / (double) span));
  }

  void update(SimulationState state) {
    clockText.set("T = " + SimulationQueries.pad(state.getTick()));
    shellClockText.set(String.format("%04d ns", state.getTick()));
    boolean acs = state.getAlgorithm() == Algorithm.ACS;
    algorithmText.set(acs ? "ACS Adaptive (RR Q=" + state.getQuantum() + "τ + Batch + Aging)"
        : "SJF Preemptive (Shortest Remaining)");
    paramBadgeText.set("Q = " + state.getQuantum() + "τ · CS = " + state.getContextSwitch()
        + "τ · Aging = ⌊Wait/" + state.getAgingDivisor() + "⌋");
    formulaText.set("⌊Wait / " + state.getAgingDivisor() + "⌋ Boost");
    workloadText.set(state.getWorkload());
    maxTickText.set("/ " + Math.max(state.getMaxTick(), state.getTimelineSpan()) + " τ");
    tier1SummaryText.set(acs ? "Round Robin (Q = " + state.getQuantum() + "τ)"
        : "Shortest Remaining First");
    tier2SummaryText.set(acs ? "Priority + Dynamic Aging" : "Single Ready Set (No Tiers)");
    demotionText.set(acs
        ? "Demotion Policy: consuming a full " + state.getQuantum()
            + "τ slice without I/O block moves the process to Tier 2 Batch Queue."
        : "SJF has no tiers: shortest remaining process always runs, CS = "
            + state.getContextSwitch() + "τ.");
    SimulationResult result = state.getResult();
    int tick = state.getTick();
    ringSaturationText.set(SimulationQueries.snapshotAt(result, tick)
        .map(s -> s.tier1Pids().size()).orElse(0) + "/8 Slots");
    agingDecayText.set(String.format("-%.2f / tick", 1.0 / Math.max(1, state.getAgingDivisor())));
    List<String> tier1 = SimulationQueries.snapshotAt(result, tick)
        .map(TickSnapshot::tier1Pids).orElse(List.of());
    ringHeadText.set(tier1.isEmpty() ? "0x00 (Empty)" : "0x00 (Slot 0)");
    ringTailText.set(tier1.isEmpty() ? "0x00 (Empty)"
        : String.format("0x%02X (Slot %d)", tier1.size() - 1, tier1.size() - 1));
    ringCapacityText.set("8 Slots / 64B");
    boolean switching = SimulationQueries.snapshotAt(result, tick)
        .map(s -> "CS".equals(s.kind())).orElse(false);
    watchdogText.set("T=" + tick + " (" + (switching ? "EXPIRED" : "ARMED") + ")");
    nextPopText.set(tier1.isEmpty() ? "Queue empty" : "Head @ 0x00 (" + tier1.get(0) + ")");
    nextAppendText.set(String.format("Tail @ 0x%02X", tier1.size() % 8));
    String demoted = SimulationQueries.snapshotAt(result, tick)
        .map(TickSnapshot::demotedPid).orElse("—");
    String reason = SimulationQueries.snapshotAt(result, tick)
        .map(TickSnapshot::demotionReason).orElse("—");
    demotionProcessesText.set(acs
        ? (!"—".equals(demoted) ? demoted
            : SimulationQueries.joinPids(
                SimulationQueries.snapshotAt(result, tick)
                    .map(TickSnapshot::tier2Pids).orElse(List.of())))
        : "N/A (SJF)");
    demotionReasonText.set(acs && !"—".equals(reason) ? reason
        : (acs ? "No demotion this tick" : "No tier demotion in SJF"));
    heapFormulaText.set("Priority_effective(t) = Priority_base - ⌊Wait_time / "
        + state.getAgingDivisor() + "⌋");
    selectedQText.set("Selected: Q = " + state.getQuantum() + "τ");
    optimalQText.set("Optimal: Q=" + Math.max(1, state.getQuantum() - 1) + ".2τ");
    sliceRegisterText.set(switching ? "EXPIRED (" + state.getContextSwitch() + "τ)"
        : "ARMED (" + state.getQuantum() + "τ)");
    updateActiveCore(state);
  }

  void updateActiveCore(SimulationState state) {
    SimulationResult result = state.getResult();
    TickSnapshot snapshot = SimulationQueries.snapshotAt(result, state.getTick()).orElse(null);
    if (snapshot == null || "IDLE".equals(snapshot.kind())) {
      activeTitleText.set("Idle / Scheduled");
      activeStatusText.set("IDLE");
      activeDetailText.set("No active process");
      csRemainingText.set("0.0 τ remaining");
      executionLockText.set("IDLE : UNLOCKED");
      dispatchLockText.set("IDLE");
      return;
    }
    if ("CS".equals(snapshot.kind())) {
      String target = SimulationQueries.nextRunningPid(result, state.getTick());
      activeTitleText.set("Yielding "
          + SimulationQueries.lastRunningPid(result, state.getTick()) + " → Dispatching " + target);
      activeStatusText.set("CONTEXT SWITCHING");
      activeDetailText.set("Context switch penalty · " + state.getContextSwitch() + "τ");
      csRemainingText.set(SimulationQueries.consecutiveCsTicks(result, state.getTick())
          + ".0 τ remaining");
      executionLockText.set(target + " : PENDING");
      dispatchLockText.set("SWITCHING");
      return;
    }
    activeTitleText.set("Executing " + snapshot.runningPid());
    activeStatusText.set("RUNNING");
    activeDetailText.set(snapshot.decision());
    csRemainingText.set("0.0 τ remaining");
    boolean t2 = ProcessState.RUNNING_T2 == snapshot.states().get(snapshot.runningPid());
    executionLockText.set(snapshot.runningPid() + " : LOCKED");
    dispatchLockText.set(t2 ? "LOCKED (T2)" : "ACTIVE");
  }

  StringProperty clockTextProperty() {
    return clockText;
  }

  StringProperty shellClockTextProperty() {
    return shellClockText;
  }

  StringProperty algorithmTextProperty() {
    return algorithmText;
  }

  StringProperty paramBadgeTextProperty() {
    return paramBadgeText;
  }

  StringProperty formulaTextProperty() {
    return formulaText;
  }

  StringProperty workloadTextProperty() {
    return workloadText;
  }

  StringProperty maxTickTextProperty() {
    return maxTickText;
  }

  StringProperty throughputTextProperty() {
    return throughputText;
  }

  StringProperty avgTurnaroundTextProperty() {
    return avgTurnaroundText;
  }

  StringProperty avgWaitingTextProperty() {
    return avgWaitingText;
  }

  StringProperty avgResponseTextProperty() {
    return avgResponseText;
  }

  StringProperty csCostTextProperty() {
    return csCostText;
  }

  StringProperty csCostDetailTextProperty() {
    return csCostDetailText;
  }

  StringProperty telemetryCountTextProperty() {
    return telemetryCountText;
  }

  StringProperty avgTurnaroundNoteTextProperty() {
    return avgTurnaroundNoteText;
  }

  StringProperty avgWaitingNoteTextProperty() {
    return avgWaitingNoteText;
  }

  StringProperty avgResponseNoteTextProperty() {
    return avgResponseNoteText;
  }

  StringProperty activeTitleTextProperty() {
    return activeTitleText;
  }

  StringProperty activeStatusTextProperty() {
    return activeStatusText;
  }

  StringProperty activeDetailTextProperty() {
    return activeDetailText;
  }

  StringProperty csRemainingTextProperty() {
    return csRemainingText;
  }

  StringProperty tier1SummaryTextProperty() {
    return tier1SummaryText;
  }

  StringProperty tier2SummaryTextProperty() {
    return tier2SummaryText;
  }

  StringProperty demotionTextProperty() {
    return demotionText;
  }

  StringProperty executionLockTextProperty() {
    return executionLockText;
  }

  StringProperty ringSaturationTextProperty() {
    return ringSaturationText;
  }

  StringProperty sliceRegisterTextProperty() {
    return sliceRegisterText;
  }

  StringProperty agingDecayTextProperty() {
    return agingDecayText;
  }

  StringProperty ringHeadTextProperty() {
    return ringHeadText;
  }

  StringProperty ringTailTextProperty() {
    return ringTailText;
  }

  StringProperty ringCapacityTextProperty() {
    return ringCapacityText;
  }

  StringProperty watchdogTextProperty() {
    return watchdogText;
  }

  StringProperty nextPopTextProperty() {
    return nextPopText;
  }

  StringProperty nextAppendTextProperty() {
    return nextAppendText;
  }

  StringProperty demotionProcessesTextProperty() {
    return demotionProcessesText;
  }

  StringProperty demotionReasonTextProperty() {
    return demotionReasonText;
  }

  StringProperty heapFormulaTextProperty() {
    return heapFormulaText;
  }

  StringProperty dispatchLockTextProperty() {
    return dispatchLockText;
  }

  StringProperty optimalQTextProperty() {
    return optimalQText;
  }

  StringProperty selectedQTextProperty() {
    return selectedQText;
  }
}
