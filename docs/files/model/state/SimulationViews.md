# SimulationViews

> Package-private builder of observable table and list projections derived from a simulation result and the current tick.

## Location

`src/main/java/com/duckos/model/state/SimulationViews.java`

## Dependencies

- `java.util.ArrayList`, `Comparator`, `HashMap`, `List`, `Map` — row assembly, effective-priority sorting, PID lookup, and snapshot maps.
- `com.duckos.data.DemotionMatrixRow`, `HeapEntry`, `PcbRow`, `QueueEntry`, `TelemetryRow`, `TimelineSegment` — observable row types produced here.
- `com.duckos.data.ProcessControlBlock` — canonical process metadata used to enrich snapshot PIDs.
- `com.duckos.enums.ProcessState` — fallback state for PCB rows when no snapshot exists.
- `com.duckos.data.SimulationResult` — source of timeline, processes, demotion matrix, and total ticks.
- `com.duckos.data.TickSnapshot` — per-tick tier lists, states, effective priorities, and waits.
- `SimulationState` and `SimulationQueries` — owner providing result/tick/config and clamped snapshot lookup.
- JavaFX: `IntegerProperty`, `SimpleIntegerProperty`, `FXCollections`, `ObservableList`.

## Fields and constants

- `timelineSpan` — `IntegerProperty` with bean name `"timelineSpan"`, default `20`; holds `max(maxTick, result.totalTicks())`.
- `timelineSegments` — `ObservableList<TimelineSegment>`; compressed result timeline plus optional `FUTURE` padding.
- `telemetryRows` — `ObservableList<TelemetryRow>`; one row per process with timing metrics.
- `demotionRows` — `ObservableList<DemotionMatrixRow>`; copied from `result.demotionMatrix()`.
- `ringSlots` — `ObservableList<QueueEntry>`; always exactly eight ring slots.
- `tier1Entries`, `tier2Entries` — `ObservableList<QueueEntry>`; per-tick ready queues with slice and aging details.
- `heapEntries` — `ObservableList<HeapEntry>`; Tier 2 processes ordered by effective priority.
- `pcbRows` — `ObservableList<PcbRow>`; one row per process with current state and synthetic addresses.

## API and hooks

- `void updateStatic(SimulationResult result, int maxTick)` — package-private; rebuilds result-level lists and the timeline span.
- `void updateTick(SimulationState state)` — package-private; rebuilds all tick-dependent lists.
- `IntegerProperty timelineSpanProperty()` — package-private accessor used by `SimulationState` for tick clamping.
- `ObservableList<TimelineSegment> timelineSegments()`.
- `ObservableList<TelemetryRow> telemetryRows()`.
- `ObservableList<DemotionMatrixRow> demotionRows()`.
- `ObservableList<QueueEntry> ringSlots()`, `tier1Entries()`, `tier2Entries()`.
- `ObservableList<HeapEntry> heapEntries()`.
- `ObservableList<PcbRow> pcbRows()`.
- No explicit constructor; the implicit package-private constructor creates the properties and lists.

## How it works

`updateStatic` starts by replacing the timeline with `result.timeline()`. `SimulationState` compresses consecutive equal slots into segments, so this list can be shorter than the number of ticks. If the simulation finished before `maxTick`, the method appends a single padding segment `new TimelineSegment(total, maxTick - total, "FUTURE", "SCHEDULED", "T<total>–T<maxTick>", "BACKGROUND")`. This FUTURE segment represents scheduled but unexecuted time and guarantees the visual timeline extends to the configured `maxTick`. `timelineSpan` is then set to `Math.max(maxTick, total)`, which also feeds `SimulationState.clampTick`. Telemetry rows are mapped from `result.processes()` using PID, type label, arrival, burst, `max(0, finishTick)`, and the three `max(0, ...)` timing values, plus the process color key. Demotion rows are copied from `result.demotionMatrix()`.

`updateTick` returns immediately if `state.getResult()` is null. It resolves the snapshot with `SimulationQueries.snapshotAt(result, state.getTick())` and takes `tier1Pids()` and `tier2Pids()` from it, using empty lists when no snapshot exists. A `HashMap` built from `result.processes()` maps PIDs back to their `ProcessControlBlock` for color keys, base priority, slice usage, and remaining burst.

Ring slots are rebuilt as exactly eight entries. For each slot below `tier1.size()`, the entry uses the PID, `"Head"` at slot zero and `"Ready"` elsewhere, location `"Slot <i>"`, the process color key or `"PRIMARY"` when the PID is unknown, and progress `1`. Remaining slots are placeholders `("Ø", "-", "Empty slot", "OUTLINE", 0)`.

Tier 1 entries map every snapshot Tier 1 PID to a `QueueEntry` with detail `"Slice <used>/<quantum>τ used"`, sub-detail `"Remaining Burst: <remaining>τ"`, the process color key, and progress `used / max(1, quantum)`. If nothing is ready, a single `"Ø"`/`"Idle"`/`"No ready processes"` placeholder is inserted.

Tier 2 entries use the snapshot's `effectivePriorities()` and `tier2Waits()` maps, falling back to the process base priority and zero wait. Each `QueueEntry` shows `"Eff Prio: <effective>"`, `"Wait: <wait>τ · Base: <base>"`, the color key, and progress `min(1, wait / max(1, agingDivisor))`. An empty Tier 2 produces an `"Ø"`/`"Idle"`/`"No demoted processes"` placeholder.

Heap entries are produced from a copy of the Tier 2 PID list sorted by effective priority ascending, with missing values treated as `Integer.MAX_VALUE`. Index zero is labelled `"Heap[0] · Root Node"` and later entries `"Heap[i] · Child"`; each `HeapEntry` carries PID, label, base priority, Tier 2 wait, effective priority, and color key.

PCB rows iterate over `result.processes()` in order. State comes from `snapshot.states()` with `ProcessState.NEW` as fallback, effective priority from `snapshot.effectivePriorities()` with the base priority as fallback, and wait from `snapshot.tier2Waits()` with zero fallback. Two synthetic hex addresses are generated from the row index: `0x00400000 + index * 0x1000` and `0x7FFF0000 - index * 0x100`. All lists are replaced with `setAll`, so JavaFX observers see list-change events.

## Inputs and outputs

- Inputs: a `SimulationResult`, a `maxTick`, a `SimulationState` supplying the current tick and configuration, and snapshot maps from `SimulationQueries`.
- Outputs: the updated `timelineSpan` property and the eight observable lists, all exposed to controllers by `SimulationState`.

## Events, state, and threading

This class owns observable JavaFX lists and one `IntegerProperty`; every `setAll` or `set` emits the corresponding JavaFX change event to bound UI controls. It registers no listeners itself and is called synchronously by `SimulationState` during recompute and tick refresh. There is no locking or threading support; it assumes the JavaFX application thread. The `SimulationResult` and its snapshots are read-only here, and process metadata objects are only read, never mutated.

## Invariants and edge cases

- `ringSlots` always contains eight entries; empty slots are placeholders rather than absent rows.
- The FUTURE padding is added only when `result.totalTicks() < maxTick` and never when the simulation runs longer than `maxTick`; `timelineSpan` is always at least `maxTick`.
- Placeholder rows keep tables non-empty for empty tiers and avoid special-case handling in controllers.
- Tier 1 and Tier 2 entries skip PIDs that cannot be resolved to a `ProcessControlBlock`, while ring slots still show those PIDs.
- Sorting for heap entries happens on a copied list, so the snapshot's `tier2Pids()` order is not modified.
- Divisions by quantum and aging divisor use `max(1, ...)` to avoid division by zero.
- A null snapshot yields `NEW` PCB states, base priorities, zero waits, and empty tier lists.

## Related files

- `src/main/java/com/duckos/model/state/SimulationState.java` — owns this helper, exposes its lists, and uses `timelineSpan` for clamping.
- `src/main/java/com/duckos/model/state/SimulationQueries.java` — supplies the clamped snapshot lookup.
- `src/main/java/com/duckos/data/SimulationResult.java` — source of timeline, processes, and demotion matrix.
- `src/main/java/com/duckos/data/TickSnapshot.java` — per-tick tier lists and maps.
- `src/main/java/com/duckos/data/TimelineSegment.java` — segment type including the synthetic FUTURE segment.
- `src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java` — consumes ring, tier, and heap rows.

## Verification

- None — no `StateCheck`, `CommandStateCheck`, or `FxmlCheck` harness sources are present in this repository.
