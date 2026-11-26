# TickSnapshot

> Immutable view of scheduler state at one discrete time step, emitted once per tick by both schedulers.

## Location

`src/main/java/com/duckos/data/TickSnapshot.java`

## Dependencies

- `java.util.List` — immutable PID lists.
- `java.util.Map` — immutable PID-to-value maps.
- `ProcessState` — enum used as the value type of the `states` map.

## Fields and constants

This is a record; all components are `private final` fields with generated accessors.

- `int tick` — the tick number.
- `String kind` — kind of tick, such as process execution, idle, or context switch.
- `String runningPid` — PID of the running process, or a kind marker for non-execution ticks.
- `List<String> tier1Pids` — PIDs classified as Tier 1 at this tick.
- `List<String> tier2Pids` — PIDs classified as Tier 2 at this tick.
- `String demotedPid` — PID demoted at this tick, or `"—"`.
- `String demotionReason` — explanation of the demotion, or `"—"`.
- `String decision` — textual scheduler decision.
- `Map<String, Integer> effectivePriorities` — PID-to-effective-priority map, primarily for Tier 2 processes.
- `Map<String, Integer> tier2Waits` — PID-to-wait-ticks map for Tier 2 processes.
- `Map<String, ProcessState> states` — PID-to-state map for every runtime process.

## API and hooks

- Canonical constructor `TickSnapshot(int tick, String kind, String runningPid, List<String> tier1Pids, List<String> tier2Pids, String demotedPid, String demotionReason, String decision, Map<String, Integer> effectivePriorities, Map<String, Integer> tier2Waits, Map<String, ProcessState> states)`.
- Accessors `tick()`, `kind()`, `runningPid()`, `tier1Pids()`, `tier2Pids()`, `demotedPid()`, `demotionReason()`, `decision()`, `effectivePriorities()`, `tier2Waits()`, and `states()`.
- `static TickSnapshot empty(int tick, String kind, String runningPid, String decision)` — convenience factory that fills empty queue lists and maps, uses `"—"` for both demotion fields, and keeps the supplied tick, kind, running PID, and decision.
- Compiler-generated `equals`, `hashCode`, and `toString`.

## How it works

`Scheduler.snapshot` builds snapshots for both algorithms. It iterates the runtime process list, records every process's `ProcessState` in a `HashMap`, and classifies PIDs into Tier 1 or Tier 2 lists based on whether the state is `READY_T1`/`RUNNING_T1` or `READY_T2`/`RUNNING_T2`. It then passes `List.copyOf` and `Map.copyOf` results to the canonical constructor, so each snapshot is an immutable point-in-time view. Effective priorities are computed by `Scheduler.effectivePriorities`, which applies aging only to waiting Tier 2 processes and freezes the base priority for a process running in Tier 2. Tier 2 waits are collected by algorithm-specific code.

`empty` is used by `PreemptiveSJF` for idle and context-switch ticks where no process is running and no queue data is relevant. `SimulationResult.snapshots()` stores every snapshot in tick order. `DemotionMatrixRow.from` formats one snapshot into a matrix row, using defaults of `0` when a Tier 2 PID is missing from the priority or wait maps. `SimulationQueries.snapshotAt` finds a snapshot by tick, `SimulationTexts` extracts queue and decision strings from it, and `SimulationViews` rebuilds all per-tick display lists from the snapshot at the current tick.

## Inputs and outputs

- Inputs: the eleven record components, typically produced by `Scheduler.snapshot` or `empty`.
- Outputs: immutable tick data consumed by matrix formatting, view rebuilding, and text generation.

## Events, state, and threading

`TickSnapshot` is immutable and thread-safe. It has no properties, setters, listeners, or event hooks. Because the canonical constructor does not itself copy its arguments, immutability depends on callers passing already-copied lists and maps, which `Scheduler.snapshot` and `empty` do.

## Invariants and edge cases

- One snapshot per tick is emitted by both schedulers and stored in tick order in `SimulationResult`.
- `empty` uses the placeholder `"—"` for `demotedPid` and `demotionReason`, matching the placeholder convention in `DemotionMatrixRow`.
- Maps and lists passed directly to the canonical constructor are not defensively copied; a caller could retain a mutable reference.
- A missing PID in `states` is treated as `ProcessState.NEW` by `SimulationViews`.
- A missing Tier 2 PID in `effectivePriorities` is treated as `0` by `DemotionMatrixRow.from` and as the process's base priority by `SimulationViews`, depending on the call site.

## Related files

- `src/main/java/com/duckos/model/scheduler/Scheduler.java` — builds snapshots with immutable copies.
- `src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java` — uses `empty` for idle and context-switch ticks.
- `src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java` — emits snapshots for ACS ticks.
- `src/main/java/com/duckos/data/DemotionMatrixRow.java` — formats snapshots into matrix rows.
- `src/main/java/com/duckos/data/SimulationResult.java` — stores all snapshots.
- `src/main/java/com/duckos/model/state/SimulationQueries.java` — looks up snapshots by tick.
- `src/main/java/com/duckos/model/state/SimulationViews.java` — translates a snapshot into UI rows.

## Verification

- `StateCheck` — would cover this type through snapshot emission in schedulers and lookup in `SimulationQueries`.
