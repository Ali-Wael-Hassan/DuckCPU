# SimulationResult

> Complete output of one scheduler run, including timeline, snapshots, matrix rows, processes, and summary metrics.

## Location

`src/main/java/com/duckos/data/SimulationResult.java`

## Dependencies

- `java.util.List` — immutable list storage and defensive copies.
- `TimelineSegment` — compressed timeline entries.
- `TickSnapshot` — per-tick state views.
- `DemotionMatrixRow` — formatted demotion matrix rows.
- `ProcessControlBlock` — runtime process state after the run.

## Fields and constants

All fields are `private final`.

- `List<TimelineSegment> timeline` — compressed timeline of execution, context switches, and idle periods.
- `List<TickSnapshot> snapshots` — one immutable snapshot per simulated tick.
- `List<DemotionMatrixRow> demotionMatrix` — matrix rows derived from the snapshots.
- `List<ProcessControlBlock> processes` — runtime process blocks with final tick values.
- `int totalTicks` — total number of simulated ticks.
- `int contextSwitches` — number of context switches performed.
- `int contextSwitchTicks` — number of ticks spent on context switches.
- `double averageWaiting` — mean waiting time across completed processes.
- `double averageTurnaround` — mean turnaround time across completed processes.
- `double averageResponse` — mean response time across completed processes.

## API and hooks

- `SimulationResult(List<TimelineSegment> timeline, List<TickSnapshot> snapshots, List<DemotionMatrixRow> demotionMatrix, List<ProcessControlBlock> processes, int totalTicks, int contextSwitches, int contextSwitchTicks, double averageWaiting, double averageTurnaround, double averageResponse)` — public constructor that defensively copies all four lists with `List.copyOf`.
- `List<TimelineSegment> timeline()`.
- `List<TickSnapshot> snapshots()`.
- `List<DemotionMatrixRow> demotionMatrix()`.
- `List<ProcessControlBlock> processes()`.
- `int totalTicks()`.
- `int contextSwitches()`.
- `int contextSwitchTicks()`.
- `double averageWaiting()`.
- `double averageTurnaround()`.
- `double averageResponse()`.

## How it works

`SimulationResult` is a pure output container. `Scheduler.finish` assembles it after a simulation: it compresses consecutive tick slots with identical kind, PID, and detail into `TimelineSegment` objects; maps every `TickSnapshot` through `DemotionMatrixRow::from`; counts context-switch ticks from slot kinds; and averages `waitingTime`, `turnaroundTime`, and `responseTime` over processes whose `finishTick >= 0`, using `Math.max(1, completed)` as divisor so an empty completed set yields zeros rather than NaN. The runtime process list is passed directly, not copied, so the result holds the final state of each simulated process.

The constructor wraps each input list with `List.copyOf`, producing an unmodifiable list and throwing `NullPointerException` for a null list or null element. Metrics and counters are stored by value.

`SimulationState` holds the current result in a field exposed by `getResult()`. `SimulationViews.updateStatic` seeds the timeline, telemetry rows, and demotion rows from it; `updateTick` reads its snapshots and processes to rebuild per-tick views. `SimulationQueries` and `SimulationTexts` look up snapshots by tick and derive contextual strings. `SimulationCockpitController` exports telemetry data derived from result processes into CSV.

## Inputs and outputs

- Inputs: the four lists and seven scalar metrics supplied by `Scheduler.finish`.
- Outputs: immutable accessors consumed by state, view, query, text, and export code.

## Events, state, and threading

The result itself is immutable and thread-safe with respect to its own fields and list contents. The `ProcessControlBlock` instances inside `processes()` remain mutable JavaFX beans, so full deep immutability is not guaranteed. No listeners are declared in this class; a new result replaces the old one in `SimulationState` on recomputation.

## Invariants and edge cases

- The four lists are unmodifiable snapshots; attempts to add or remove elements fail with `UnsupportedOperationException`.
- `List.copyOf` rejects null elements, so callers must filter nulls before construction.
- The averages are already computed by `Scheduler.finish`; this class performs no aggregation.
- If no process finishes, all three averages are `0.0` because the divisor is forced to at least one.
- `totalTicks` is set from the number of tick slots, which includes context-switch and idle ticks.

## Related files

- `src/main/java/com/duckos/model/scheduler/Scheduler.java` — constructs results in `finish`.
- `src/main/java/com/duckos/model/state/SimulationState.java` — stores and exposes the current result.
- `src/main/java/com/duckos/model/state/SimulationViews.java` — derives UI lists from a result.
- `src/main/java/com/duckos/model/state/SimulationQueries.java` — performs snapshot lookups against a result.
- `src/main/java/com/duckos/data/TimelineSegment.java` — timeline element type.
- `src/main/java/com/duckos/data/TickSnapshot.java` — snapshot element type.
- `src/main/java/com/duckos/data/DemotionMatrixRow.java` — matrix element type.

## Verification

- `StateCheck` — would cover this type through result assembly in `Scheduler.finish` and state storage in `SimulationState`.
