# PreemptiveSJF

> Runs the process with the shortest remaining time each tick, preempts when a
> shorter candidate appears, and charges a context switch on each dispatch change.

## Location

`src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java`

## Dependencies

- `Scheduler` — superclass providing config, slot factories, `safetyLimit()`, `snapshot()`, and `finish()`.
- `com.duckos.data.ProcessControlBlock` — runtime processes with remaining time, arrival, and PID.
- `com.duckos.enums.ProcessState` — `NEW`, `READY_T1`, `RUNNING_T1`, `DONE`.
- `com.duckos.data.SimulationConfig` — supplies the context-switch penalty.
- `com.duckos.data.SimulationResult` — return value from `finish()`.
- `com.duckos.data.TickSnapshot` — immutable per-tick output.
- `java.util.ArrayList`, `List`, `Map` — slot and snapshot accumulation and empty priority/wait maps.

## Fields and constants

- No instance fields. State is local to `simulate()`: `runtime`, `slots`,
  `snapshots`, `pending`, `contextSwitches`, `limit`, `tick`, `running`,
  `lastExecuted`, `switchTarget`, `switchFrom`, and `switchTicksLeft`.
- Inherits `protected final SimulationConfig config` and the protected kind and
  color constants from `Scheduler`.

## API and hooks

- `public PreemptiveSJF(SimulationConfig config)` — passes the config to the superclass.
- `public SimulationResult simulate(List<ProcessControlBlock> specs)` — override containing the full simulation loop.
- `private static boolean precedes(ProcessControlBlock candidate, ProcessControlBlock incumbent)` — deterministic shortest-remaining-time ordering.

## How it works

`simulate()` creates runtime copies with `runtimeCopies(specs)` and derives a
loop bound with `safetyLimit()`. Each loop iteration performs these steps:

1. Admit every `NEW` process whose arrival is at or before the current tick into
   `READY_T1`. Increment `waitTicks` for each `READY_T1` process.
2. If a `switchTarget` is pending, emit one `CS` slot and an empty-style
   snapshot per remaining penalty tick. When the counter reaches zero, install
   the target as `running`, set it to `RUNNING_T1`, and set `lastExecuted`.
3. Scan all processes in `READY_T1` or `RUNNING_T1` and choose the one that
   `precedes()` the current best. The comparison uses remaining time first,
   then arrival, then PID.
4. If the chosen process is not the current `running` process, set the old
   process back to `READY_T1` and clear `running`. Its partial work stays in
   `remaining`.
5. If `running` is null and the best process differs from `lastExecuted`, stage
   a context switch and continue before executing.
6. If no candidate exists, emit an `IDLE` slot and an empty snapshot, reset
   `lastExecuted`, and advance the tick.
7. Execute the selected process: record `firstRunTick`, decrement `remaining`,
   add a process slot, and emit a snapshot with empty effective-priority and
   Tier 2 wait maps. Advance the tick. If `remaining` reached zero, record
   `finishTick`, set `DONE`, clear `running`, and decrement `pending`.

`simulate()` ends with `finish(runtime, slots, snapshots, contextSwitches)`.

## Inputs and outputs

- Inputs: the `SimulationConfig` supplied at construction and the process specs passed to `simulate`.
- Outputs: a `SimulationResult` with compressed timeline segments, one snapshot
  per emitted tick, a demotion matrix with placeholder tier fields, runtime
  PCBs, context-switch counts, and average metrics.

## Events, state, and threading

The class has no fields and therefore no state between calls. It mutates only
runtime copies, leaving caller-owned specs unchanged. There are no observable
properties, listeners, or events. Execution is synchronous on the calling
thread and unsynchronized.

## Invariants and edge cases

- Selection is recomputed every tick, so a newly arrived shorter process can
  preempt immediately.
- `precedes()` resolves equal remaining times by earlier arrival and then PID.
- A preempted process returns to `READY_T1` before any context switch is staged.
- Context switches are skipped when `contextSwitch == 0` or when the same PID
  is dispatched consecutively.
- Idle and context-switch snapshots use `TickSnapshot.empty()`, so their tier
  lists, states, priorities, and waits are empty.
- There is no quantum, tier, demotion, or aging logic.
- `safetyLimit()` bounds the loop even for malformed inputs.

## Related files

- `src/main/java/com/duckos/model/scheduler/Scheduler.java` — superclass and shared helpers.
- `src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java` — alternative two-tier algorithm.
- `src/main/java/com/duckos/model/state/SimulationState.java` — selects this scheduler for `Algorithm.SJF`.
- `src/main/java/com/duckos/data/ProcessControlBlock.java` — runtime state mutated during simulation.
- `src/main/java/com/duckos/data/TickSnapshot.java` — per-tick record consumed by views and texts.

## Verification

- No harness source is committed. The supplied reference traces in
  `docs/testcases.md` exercise ACS; no SJF-specific trace is supplied there.
