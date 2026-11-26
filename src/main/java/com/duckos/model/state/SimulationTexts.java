package com.duckos.model.state;

import java.util.List;

import com.duckos.enums.Algorithm;
import com.duckos.enums.ProcessState;
import com.duckos.data.SimulationResult;
import com.duckos.data.TickSnapshot;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

// Role: Builds all derived text labels for the cockpit

final class SimulationTexts {

  private final StringProperty clockText = new SimpleStringProperty(this, "clockText", "T = 11");
  private final StringProperty shellClockText =
      new SimpleStringProperty(this, "shellClockText", "0011 ns");
  private final StringProperty algorithmText =
      new SimpleStringProperty(this, "algorithmText", "ACS Adaptive (Q=3τ)");
  private final StringProperty paramBadgeText =
      new SimpleStringProperty(this, "paramBadgeText", "Q = 3τ - CS = 1τ - Aging = ⌊Wait/4⌋");
  private final StringProperty formulaText =
      new SimpleStringProperty(this, "formulaText", "⌊Wait / 4⌋ Boost");
  private final StringProperty workloadText =
      new SimpleStringProperty(this, "workloadText", "TC-02 (CS=1, Active)");
  private final StringProperty maxTickText =
      new SimpleStringProperty(this, "maxTickText", "/ 20 τ");
  private final StringProperty throughputText =
      new SimpleStringProperty(this, "throughputText", "Throughput: 0.00 tasks/τ");
  private final StringProperty avgTurnaroundText =
      new SimpleStringProperty(this, "avgTurnaroundText", "0.00τ");
  private final StringProperty avgWaitingText =
      new SimpleStringProperty(this, "avgWaitingText", "0.00τ");
  private final StringProperty avgResponseText =
      new SimpleStringProperty(this, "avgResponseText", "0.00τ");
  private final StringProperty csCostText = new SimpleStringProperty(this, "csCostText", "0τ");
  private final StringProperty csCostDetailText =
      new SimpleStringProperty(this, "csCostDetailText", "0% of timeline");
  private final StringProperty telemetryCountText =
      new SimpleStringProperty(this, "telemetryCountText", "N=3 Registered");
  private final StringProperty avgTurnaroundNoteText =
      new SimpleStringProperty(this, "avgTurnaroundNoteText", "full run");
  private final StringProperty avgWaitingNoteText =
      new SimpleStringProperty(this, "avgWaitingNoteText", "CS=1τ");
  private final StringProperty avgResponseNoteText =
      new SimpleStringProperty(this, "avgResponseNoteText", "first dispatch");
  private final StringProperty activeTitleText =
      new SimpleStringProperty(this, "activeTitleText", "Idle / Scheduled");
  private final StringProperty activeStatusText =
      new SimpleStringProperty(this, "activeStatusText", "IDLE");
  private final StringProperty activeDetailText =
      new SimpleStringProperty(this, "activeDetailText", "No active process");
  private final StringProperty csRemainingText =
      new SimpleStringProperty(this, "csRemainingText", "0.0 τ remaining");
  private final StringProperty tier1SummaryText =
      new SimpleStringProperty(this, "tier1SummaryText", "Round Robin (Q = 3τ)");
  private final StringProperty tier2SummaryText =
      new SimpleStringProperty(this, "tier2SummaryText", "Priority + Dynamic Aging");
  private final StringProperty demotionText =
      new SimpleStringProperty(
          this, "demotionText", "Processes consuming a full 3τ slice demote to Tier 2.");
  private final StringProperty executionLockText =
      new SimpleStringProperty(this, "executionLockText", "P1 : LOCKED");
  private final StringProperty ringSaturationText =
      new SimpleStringProperty(this, "ringSaturationText", "3/8 Slots");
  private final StringProperty sliceRegisterText =
      new SimpleStringProperty(this, "sliceRegisterText", "EXPIRED (0τ)");
  private final StringProperty agingDecayText =
      new SimpleStringProperty(this, "agingDecayText", "-0.25 / tick");
  private final StringProperty ringHeadText =
      new SimpleStringProperty(this, "ringHeadText", "0x00 (Slot 0)");
  private final StringProperty ringTailText =
      new SimpleStringProperty(this, "ringTailText", "0x02 (Slot 2)");
  private final StringProperty ringCapacityText =
      new SimpleStringProperty(this, "ringCapacityText", "8 Slots / 64B");
  private final StringProperty watchdogText =
      new SimpleStringProperty(this, "watchdogText", "T=11 (EXPIRED)");
  private final StringProperty nextPopText =
      new SimpleStringProperty(this, "nextPopText", "Head @ 0x00");
  private final StringProperty nextAppendText =
      new SimpleStringProperty(this, "nextAppendText", "Tail @ 0x02");
  private final StringProperty demotionProcessesText =
      new SimpleStringProperty(this, "demotionProcessesText", "P1 + P3");
  private final StringProperty demotionReasonText =
      new SimpleStringProperty(this, "demotionReasonText", "Exhausted Quantum (3τ elapsed)");
  private final StringProperty heapFormulaText =
      new SimpleStringProperty(
          this, "heapFormulaText", "Priority_effective(t) = Priority_base - ⌊Wait_time / 4⌋");
  private final StringProperty dispatchLockText =
      new SimpleStringProperty(this, "dispatchLockText", "ACTIVE");
  private final StringProperty optimalQText =
      new SimpleStringProperty(this, "optimalQText", "Optimal: Q=3.2τ");
  private final StringProperty selectedQText =
      new SimpleStringProperty(this, "selectedQText", "Selected: Q = 3τ");

  // Role: Refresh aggregate metric labels
  void updateMetrics(SimulationState state) {
    // Stage 1: Read current state
    SimulationResult result = state.getResult();
    if (result == null) {
      return;
    }
    avgTurnaroundText.set(String.format("%.2fτ", result.averageTurnaround()));
    avgWaitingText.set(String.format("%.2fτ", result.averageWaiting()));
    avgResponseText.set(String.format("%.2fτ", result.averageResponse()));
    csCostText.set(result.contextSwitchTicks() + "τ");
    int span = Math.max(1, result.totalTicks());
    csCostDetailText.set(
        String.format("%.0f%% of timeline", 100.0 * result.contextSwitchTicks() / span));
    telemetryCountText.set("N=" + result.processes().size() + " Registered");
    avgTurnaroundNoteText.set(result.processes().size() + " tasks");
    avgWaitingNoteText.set("CS=" + state.getContextSwitch() + "τ");
    avgResponseNoteText.set("first dispatch");
    throughputText.set(
        String.format("Throughput: %.2f tasks/τ", result.processes().size() / (double) span));
  }

  // Role: Refresh all derived text labels
  void update(SimulationState state) {
    // Stage 1: Read current state
    clockText.set("T = " + SimulationQueries.pad(state.getTick()));
    shellClockText.set(String.format("%04d ns", state.getTick()));
    boolean acs = state.getAlgorithm() == Algorithm.ACS;
    algorithmText.set(
        acs
            ? "ACS Adaptive (RR Q=" + state.getQuantum() + "τ + Batch + Aging)"
            : "SJF Preemptive (Shortest Remaining)");
    paramBadgeText.set(
        "Q = "
            + state.getQuantum()
            + "τ - CS = "
            + state.getContextSwitch()
            + "τ - Aging = ⌊Wait/"
            + state.getAgingDivisor()
            + "⌋");
    formulaText.set("⌊Wait / " + state.getAgingDivisor() + "⌋ Boost");
    workloadText.set(state.getWorkload());
    maxTickText.set("/ " + Math.max(state.getMaxTick(), state.getTimelineSpan()) + " τ");
    tier1SummaryText.set(
        acs ? "Round Robin (Q = " + state.getQuantum() + "τ)" : "Shortest Remaining First");
    tier2SummaryText.set(acs ? "Priority + Dynamic Aging" : "Single Ready Set (No Tiers)");
    demotionText.set(
        acs
            ? "Demotion Policy: consuming a full "
                + state.getQuantum()
                + "τ slice without I/O block moves the process to Tier 2 Batch Queue."
            : "SJF has no tiers: shortest remaining process always runs, CS = "
                + state.getContextSwitch()
                + "τ.");
    SimulationResult result = state.getResult();
    int tick = state.getTick();
    ringSaturationText.set(
        SimulationQueries.snapshotAt(result, tick).map(s -> s.tier1Pids().size()).orElse(0)
            + "/8 Slots");
    agingDecayText.set(String.format("-%.2f / tick", 1.0 / Math.max(1, state.getAgingDivisor())));
    List<String> tier1 =
        SimulationQueries.snapshotAt(result, tick).map(TickSnapshot::tier1Pids).orElse(List.of());
    ringHeadText.set(tier1.isEmpty() ? "0x00 (Empty)" : "0x00 (Slot 0)");
    ringTailText.set(
        tier1.isEmpty()
            ? "0x00 (Empty)"
            : String.format("0x%02X (Slot %d)", tier1.size() - 1, tier1.size() - 1));
    ringCapacityText.set("8 Slots / 64B");
    boolean switching =
        SimulationQueries.snapshotAt(result, tick).map(s -> "CS".equals(s.kind())).orElse(false);
    watchdogText.set("T=" + tick + " (" + (switching ? "EXPIRED" : "ARMED") + ")");
    nextPopText.set(tier1.isEmpty() ? "Queue empty" : "Head @ 0x00 (" + tier1.get(0) + ")");
    nextAppendText.set(String.format("Tail @ 0x%02X", tier1.size() % 8));
    String demoted =
        SimulationQueries.snapshotAt(result, tick).map(TickSnapshot::demotedPid).orElse("—");
    String reason =
        SimulationQueries.snapshotAt(result, tick).map(TickSnapshot::demotionReason).orElse("—");
    demotionProcessesText.set(
        acs
            ? (!"—".equals(demoted)
                ? demoted
                : SimulationQueries.joinPids(
                    SimulationQueries.snapshotAt(result, tick)
                        .map(TickSnapshot::tier2Pids)
                        .orElse(List.of())))
            : "N/A (SJF)");
    demotionReasonText.set(
        acs && !"—".equals(reason)
            ? reason
            : (acs ? "No demotion this tick" : "No tier demotion in SJF"));
    heapFormulaText.set(
        "Priority_effective(t) = Priority_base - ⌊Wait_time / " + state.getAgingDivisor() + "⌋");
    selectedQText.set("Selected: Q = " + state.getQuantum() + "τ");
    optimalQText.set("Optimal: Q=" + Math.max(1, state.getQuantum() - 1) + ".2τ");
    sliceRegisterText.set(
        switching
            ? "EXPIRED (" + state.getContextSwitch() + "τ)"
            : "ARMED (" + state.getQuantum() + "τ)");
    updateActiveCore(state);
  }

  // Role: Refresh active-core labels
  void updateActiveCore(SimulationState state) {
    // Stage 1: Read current state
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
      activeTitleText.set(
          "Yielding "
              + SimulationQueries.lastRunningPid(result, state.getTick())
              + " → Dispatching "
              + target);
      activeStatusText.set("CONTEXT SWITCHING");
      activeDetailText.set("Context switch penalty - " + state.getContextSwitch() + "τ");
      csRemainingText.set(
          SimulationQueries.consecutiveCsTicks(result, state.getTick()) + ".0 τ remaining");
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

  // Role: Expose clock text as an observable property
  StringProperty clockTextProperty() {
    // Stage 1: Expose the observable property
    return clockText;
  }

  // Role: Expose shell clock text as an observable property
  StringProperty shellClockTextProperty() {
    // Stage 1: Expose the observable property
    return shellClockText;
  }

  // Role: Expose algorithm text as an observable property
  StringProperty algorithmTextProperty() {
    // Stage 1: Expose the observable property
    return algorithmText;
  }

  // Role: Expose param badge text as an observable property
  StringProperty paramBadgeTextProperty() {
    // Stage 1: Expose the observable property
    return paramBadgeText;
  }

  // Role: Expose formula text as an observable property
  StringProperty formulaTextProperty() {
    // Stage 1: Expose the observable property
    return formulaText;
  }

  // Role: Expose workload text as an observable property
  StringProperty workloadTextProperty() {
    // Stage 1: Expose the observable property
    return workloadText;
  }

  // Role: Expose max tick text as an observable property
  StringProperty maxTickTextProperty() {
    // Stage 1: Expose the observable property
    return maxTickText;
  }

  // Role: Expose throughput text as an observable property
  StringProperty throughputTextProperty() {
    // Stage 1: Expose the observable property
    return throughputText;
  }

  // Role: Expose avg turnaround text as an observable property
  StringProperty avgTurnaroundTextProperty() {
    // Stage 1: Expose the observable property
    return avgTurnaroundText;
  }

  // Role: Expose avg waiting text as an observable property
  StringProperty avgWaitingTextProperty() {
    // Stage 1: Expose the observable property
    return avgWaitingText;
  }

  // Role: Expose avg response text as an observable property
  StringProperty avgResponseTextProperty() {
    // Stage 1: Expose the observable property
    return avgResponseText;
  }

  // Role: Expose cs cost text as an observable property
  StringProperty csCostTextProperty() {
    // Stage 1: Expose the observable property
    return csCostText;
  }

  // Role: Expose cs cost detail text as an observable property
  StringProperty csCostDetailTextProperty() {
    // Stage 1: Expose the observable property
    return csCostDetailText;
  }

  // Role: Expose telemetry count text as an observable property
  StringProperty telemetryCountTextProperty() {
    // Stage 1: Expose the observable property
    return telemetryCountText;
  }

  // Role: Expose avg turnaround note text as an observable property
  StringProperty avgTurnaroundNoteTextProperty() {
    // Stage 1: Expose the observable property
    return avgTurnaroundNoteText;
  }

  // Role: Expose avg waiting note text as an observable property
  StringProperty avgWaitingNoteTextProperty() {
    // Stage 1: Expose the observable property
    return avgWaitingNoteText;
  }

  // Role: Expose avg response note text as an observable property
  StringProperty avgResponseNoteTextProperty() {
    // Stage 1: Expose the observable property
    return avgResponseNoteText;
  }

  // Role: Expose active title text as an observable property
  StringProperty activeTitleTextProperty() {
    // Stage 1: Expose the observable property
    return activeTitleText;
  }

  // Role: Expose active status text as an observable property
  StringProperty activeStatusTextProperty() {
    // Stage 1: Expose the observable property
    return activeStatusText;
  }

  // Role: Expose active detail text as an observable property
  StringProperty activeDetailTextProperty() {
    // Stage 1: Expose the observable property
    return activeDetailText;
  }

  // Role: Expose cs remaining text as an observable property
  StringProperty csRemainingTextProperty() {
    // Stage 1: Expose the observable property
    return csRemainingText;
  }

  // Role: Expose tier1 summary text as an observable property
  StringProperty tier1SummaryTextProperty() {
    // Stage 1: Expose the observable property
    return tier1SummaryText;
  }

  // Role: Expose tier2 summary text as an observable property
  StringProperty tier2SummaryTextProperty() {
    // Stage 1: Expose the observable property
    return tier2SummaryText;
  }

  // Role: Expose demotion text as an observable property
  StringProperty demotionTextProperty() {
    // Stage 1: Expose the observable property
    return demotionText;
  }

  // Role: Expose execution lock text as an observable property
  StringProperty executionLockTextProperty() {
    // Stage 1: Expose the observable property
    return executionLockText;
  }

  // Role: Expose ring saturation text as an observable property
  StringProperty ringSaturationTextProperty() {
    // Stage 1: Expose the observable property
    return ringSaturationText;
  }

  // Role: Expose slice register text as an observable property
  StringProperty sliceRegisterTextProperty() {
    // Stage 1: Expose the observable property
    return sliceRegisterText;
  }

  // Role: Expose aging decay text as an observable property
  StringProperty agingDecayTextProperty() {
    // Stage 1: Expose the observable property
    return agingDecayText;
  }

  // Role: Expose ring head text as an observable property
  StringProperty ringHeadTextProperty() {
    // Stage 1: Expose the observable property
    return ringHeadText;
  }

  // Role: Expose ring tail text as an observable property
  StringProperty ringTailTextProperty() {
    // Stage 1: Expose the observable property
    return ringTailText;
  }

  // Role: Expose ring capacity text as an observable property
  StringProperty ringCapacityTextProperty() {
    // Stage 1: Expose the observable property
    return ringCapacityText;
  }

  // Role: Expose watchdog text as an observable property
  StringProperty watchdogTextProperty() {
    // Stage 1: Expose the observable property
    return watchdogText;
  }

  // Role: Expose next pop text as an observable property
  StringProperty nextPopTextProperty() {
    // Stage 1: Expose the observable property
    return nextPopText;
  }

  // Role: Expose next append text as an observable property
  StringProperty nextAppendTextProperty() {
    // Stage 1: Expose the observable property
    return nextAppendText;
  }

  // Role: Expose demotion processes text as an observable property
  StringProperty demotionProcessesTextProperty() {
    // Stage 1: Expose the observable property
    return demotionProcessesText;
  }

  // Role: Expose demotion reason text as an observable property
  StringProperty demotionReasonTextProperty() {
    // Stage 1: Expose the observable property
    return demotionReasonText;
  }

  // Role: Expose heap formula text as an observable property
  StringProperty heapFormulaTextProperty() {
    // Stage 1: Expose the observable property
    return heapFormulaText;
  }

  // Role: Expose dispatch lock text as an observable property
  StringProperty dispatchLockTextProperty() {
    // Stage 1: Expose the observable property
    return dispatchLockText;
  }

  // Role: Expose optimal qtext as an observable property
  StringProperty optimalQTextProperty() {
    // Stage 1: Expose the observable property
    return optimalQText;
  }

  // Role: Expose selected qtext as an observable property
  StringProperty selectedQTextProperty() {
    // Stage 1: Expose the observable property
    return selectedQText;
  }
}
