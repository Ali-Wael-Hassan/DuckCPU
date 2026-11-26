# SimulationTexts

> Package-private owner of the observable string labels derived from configuration, results, and the current tick.

## Location

`src/main/java/com/duckos/model/state/SimulationTexts.java`

## Dependencies

- `java.util.List` — tier PID lists used by the next-pop and demotion labels.
- `com.duckos.enums.Algorithm` — distinguishes ACS from SJF text.
- `com.duckos.enums.ProcessState` — detects `RUNNING_T2` for the dispatch-lock label.
- `com.duckos.data.SimulationResult` — supplies metrics and process count.
- `com.duckos.data.TickSnapshot` — supplies tier PIDs, kind, decision, demotion data, and states.
- `SimulationState` and `SimulationQueries` — owner of the config/result/tick being rendered and shared snapshot lookups.
- JavaFX: `SimpleStringProperty`, `StringProperty` — bindable labels.

## Fields and constants

All fields are `StringProperty` instances created with `this` as bean and a matching bean name. Each has a literal default used before the first update:

- `clockText` (`"T = 11"`), `shellClockText` (`"0011 ns"`) — current tick in short and shell-style form.
- `algorithmText` (`"ACS Adaptive (Q=3τ)"`), `paramBadgeText` (`"Q = 3τ · CS = 1τ · Aging = ⌊Wait/4⌋"`), `formulaText` (`"⌊Wait / 4⌋ Boost"`) — algorithm and parameter summary.
- `workloadText` (`"TC-02 (CS=1, Active)"`), `maxTickText` (`"/ 20 τ"`) — workload label and timeline extent.
- `throughputText` (`"Throughput: 0.00 tasks/τ"`) — completed tasks per tick.
- `avgTurnaroundText`, `avgWaitingText`, `avgResponseText` (all `"0.00τ"`) — formatted mean metrics.
- `csCostText` (`"0τ"`), `csCostDetailText` (`"0% of timeline"`) — absolute and relative context-switch cost.
- `telemetryCountText` (`"N=3 Registered"`), `avgTurnaroundNoteText` (`"full run"`), `avgWaitingNoteText` (`"CS=1τ"`), `avgResponseNoteText` (`"first dispatch"`) — secondary metric notes.
- `activeTitleText` (`"Idle / Scheduled"`), `activeStatusText` (`"IDLE"`), `activeDetailText` (`"No active process"`), `csRemainingText` (`"0.0 τ remaining"`) — active-core headline and switch remaining time.
- `tier1SummaryText` (`"Round Robin (Q = 3τ)"`), `tier2SummaryText` (`"Priority + Dynamic Aging"`), `demotionText` (full-slice demotion explanation) — tier policy descriptions.
- `executionLockText` (`"P1 : LOCKED"`), `dispatchLockText` (`"ACTIVE"`) — core ownership and dispatch state.
- `ringSaturationText` (`"3/8 Slots"`), `sliceRegisterText` (`"EXPIRED (0τ)"`), `agingDecayText` (`"-0.25 / tick"`), `ringHeadText` (`"0x00 (Slot 0)"`), `ringTailText` (`"0x02 (Slot 2)"`), `ringCapacityText` (`"8 Slots / 64B"`), `watchdogText` (`"T=11 (EXPIRED)"`), `nextPopText` (`"Head @ 0x00"`), `nextAppendText` (`"Tail @ 0x02"`) — ring/heap hardware-style readouts.
- `demotionProcessesText` (`"P1 + P3"`), `demotionReasonText` (`"Exhausted Quantum (3τ elapsed)"`), `heapFormulaText` (effective-priority formula), `optimalQText` (`"Optimal: Q=3.2τ"`), `selectedQText` (`"Selected: Q = 3τ"`) — demotion and Q guidance.

## API and hooks

- `void updateMetrics(SimulationState state)` — package-private; refreshes result-wide metric labels.
- `void update(SimulationState state)` — package-private; refreshes all configuration and tick-dependent labels, then calls `updateActiveCore`.
- `void updateActiveCore(SimulationState state)` — package-private; refreshes the active-core labels from the current snapshot.
- One package-private accessor per property, for example `clockTextProperty()`, `algorithmTextProperty()`, `throughputTextProperty()`, `activeStatusTextProperty()`, `demotionReasonTextProperty()`, and so on for all fields above. There is no explicit constructor; the implicit package-private constructor creates the properties.

## How it works

`updateMetrics` first returns if `state.getResult()` is null. It formats `averageTurnaround()`, `averageWaiting()`, and `averageResponse()` with `"%.2fτ"`, and `contextSwitchTicks()` as `"<n>τ"`. The percentage of the timeline spent switching uses `span = Math.max(1, result.totalTicks())` and is formatted with `"%.0f%% of timeline"`. `telemetryCountText` becomes `"N=<process count> Registered"`, `avgTurnaroundNoteText` becomes `"<count> tasks"`, `avgWaitingNoteText` becomes `"CS=<state.getContextSwitch()>τ"`, `avgResponseNoteText` stays `"first dispatch"`, and throughput is `"Throughput: %.2f tasks/τ"` using `process count / span`.

`update` rewrites the configuration-level labels. `clockText` uses `SimulationQueries.pad(state.getTick())` and `shellClockText` uses `"%04d ns"`. `algorithmText` is ACS-specific (`"ACS Adaptive (RR Q=<q>τ + Batch + Aging)"`) or `"SJF Preemptive (Shortest Remaining)"`. `paramBadgeText` and `formulaText` embed the current quantum and aging divisor. `maxTickText` uses `max(state.getMaxTick(), state.getTimelineSpan())`. Tier summaries, the demotion explanation, and `heapFormulaText` switch between ACS and SJF wording; SJF states that it has no tiers and no demotion.

Tick-dependent labels are read from `SimulationQueries.snapshotAt(result, tick)` at each point. `ringSaturationText` is `"<tier1 PID count>/8 Slots"`. `agingDecayText` is `"-%.2f / tick"` from `1.0 / max(1, agingDivisor)`. `ringHeadText` reports an empty ring or slot zero; `ringTailText` formats slot `tier1.size() - 1` as `0x%02X`; `nextPopText` names `tier1.get(0)`; `nextAppendText` formats `tier1.size() % 8` as a hex tail index. `watchdogText` is `"ARMED"` or `"EXPIRED"` based on whether the snapshot kind is `"CS"`; `sliceRegisterText` mirrors that with the context-switch or quantum value. `demotionProcessesText` prefers the snapshot's `demotedPid()`, falls back to joining `tier2Pids()`, and is `"N/A (SJF)"` for SJF; `demotionReasonText` uses the snapshot reason, `"No demotion this tick"`, or `"No tier demotion in SJF"`. `selectedQText` shows the quantum and `optimalQText` shows `max(1, q - 1)` followed by the literal `.2τ`. Finally `update` calls `updateActiveCore`.

`updateActiveCore` has three branches. With no snapshot or an `"IDLE"` kind it writes idle titles, `"IDLE"` status, `"No active process"`, zero context-switch remaining, `"IDLE : UNLOCKED"`, and `"IDLE"` dispatch state. With a `"CS"` kind it describes a handoff using `lastRunningPid` and `nextRunningPid`, sets status `"CONTEXT SWITCHING"`, shows the configured CS penalty, sets remaining time from `consecutiveCsTicks`, and marks the target process `"PENDING"` with dispatch `"SWITCHING"`. Otherwise it shows `"Executing <pid>"`, status `"RUNNING"`, the snapshot decision as detail, `"P1 : LOCKED"`-style execution lock for the running PID, and dispatch `"LOCKED (T2)"` when `states().get(runningPid)` is `ProcessState.RUNNING_T2` or `"ACTIVE"` otherwise.

## Inputs and outputs

- Inputs: a `SimulationState` providing algorithm, quantum, context switch, aging divisor, tick, max tick, workload, timeline span, and result, plus snapshots reached through `SimulationQueries`.
- Outputs: updates to all `StringProperty` labels; these are the properties exposed by `SimulationState` for FXML binding.

## Events, state, and threading

All state is held in JavaFX `StringProperty` instances, so setting a label emits a JavaFX invalidation/change event for any bound control. This class registers no listeners of its own; it is driven by `SimulationState`, which calls `updateMetrics` on recompute and `update` on tick changes, workload/preset changes, and recompute. Multiple `snapshotAt` calls are made per update, each returning the same immutable snapshot for the current tick. There is no locking or thread handoff; updates are assumed to occur on the JavaFX application thread.

## Invariants and edge cases

- `updateMetrics` is a no-op when no result exists, leaving the literal defaults in place.
- Snapshot-derived labels fall back to zero counts, empty lists, or `"—"` when no snapshot is available.
- The aging decay and visualization progress values guard division by zero through `max(1, agingDivisor)` or `max(1, quantum)`.
- `optimalQText` never drops below `Q=1.2τ` because of `max(1, q - 1)`.
- The `RUNNING_T2` dispatch-lock lookup reads the states map directly; a missing PID yields null and therefore `"ACTIVE"`.
- Default strings are illustrative placeholders, not computed values, until the first `update` call.

## Related files

- `src/main/java/com/duckos/model/state/SimulationState.java` — owns this helper and exposes its properties.
- `src/main/java/com/duckos/model/state/SimulationQueries.java` — provides snapshot lookup, previous/next PID, CS counting, joining, and padding.
- `src/main/java/com/duckos/data/SimulationResult.java` — source of metric values and process count.
- `src/main/java/com/duckos/data/TickSnapshot.java` — source of tick-dependent display data.
- `src/main/java/com/duckos/enums/ProcessState.java` — distinguishes Tier 2 running state.
- `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` — binds these labels into the cockpit UI.

## Verification

- None — no `StateCheck`, `CommandStateCheck`, or `FxmlCheck` harness sources are present in this repository.
