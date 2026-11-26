# AdaptiveContainerScheduler

> Runs Tier 1 as a FIFO round-robin ring, demotes processes that exhaust a full
> quantum into Tier 2, and dispatches Tier 2 by aged priority without preemption.

## Location

`src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java`

## Dependencies

- `Scheduler` — superclass providing config, slot factories, `safetyLimit()`, `effectivePriorities()`, `snapshot()`, and `finish()`.
- `com.duckos.data.ProcessControlBlock` — runtime process objects with remaining time, tier, state, and timing fields.
- `com.duckos.enums.ProcessState` — `NEW`, `READY_T1`, `RUNNING_T1`, `READY_T2`, `RUNNING_T2`, `DONE`.
- `com.duckos.enums.ProcessTier` — `T1` or `T2` tier assignment.
- `com.duckos.data.SimulationConfig` — supplies quantum, context switch, and aging divisor.
- `com.duckos.data.SimulationResult` — return value from `finish()`.
- `com.duckos.data.TickSnapshot` — immutable per-tick output.
- `java.util.ArrayDeque`, `Queue` — FIFO Tier 1 ring.
- `java.util.ArrayList`, `List` — slot, snapshot, and Tier 2 ready collections.
- `java.util.HashMap`, `Map` — Tier 2 wait map passed to `snapshot()`.

## Fields and constants

- `private static final String NONE = "—"` — placeholder for empty demotion and reason fields.
- No instance fields. All simulation state is local to `simulate()`: `runtime`,
  `tier1`, `tier2`, `slots`, `snapshots`, `pending`, `contextSwitches`, `limit`,
  `tick`, `running`, `lastExecuted`, `switchTarget`, `switchFrom`,
  `switchTicksLeft`, `quantumLeft`, and `runningTier2`.
- Inherits `protected final SimulationConfig config` and the protected kind and
  color constants from `Scheduler`.

## API and hooks

- `public AdaptiveContainerScheduler(SimulationConfig config)` — passes the config to the superclass.
- `public SimulationResult simulate(List<ProcessControlBlock> specs)` — override containing the full simulation loop.
- `private ProcessControlBlock selectHighestPriority(List<ProcessControlBlock> tier2, int tick)` — picks and removes the Tier 2 waiter with the best aged priority.
- `private int agedPriority(ProcessControlBlock process, int tick)` — computes `basePriority - wait / agingDivisor`.
- `private static boolean isBefore(ProcessControlBlock a, ProcessControlBlock b)` — breaks priority ties by arrival, then PID.
- `private static void startRunning(ProcessControlBlock process, boolean tier2)` — sets `RUNNING_T1` or `RUNNING_T2`.
- `private static void complete(ProcessControlBlock process, int tick)` — records `finishTick` and sets `DONE`.
- `private void executeTick(...)` — decrements remaining time and records the slot and snapshot.
- `private TickSnapshot snap(...)` — fills Tier 2 waits and calls the inherited `snapshot()` helper.

## How it works

`simulate()` starts with `runtimeCopies(specs)` and derives a loop bound with
`safetyLimit()`. The loop performs these steps:

1. Admit every `NEW` process whose arrival is at or before the current tick into
   `tier1` and set it to `READY_T1`.
2. If a `switchTarget` is pending, emit one `CS` slot and snapshot per remaining
   penalty tick. When the counter reaches zero, install the target as `running`,
   set `lastExecuted`, and reset `quantumLeft` for Tier 1 dispatch.
3. If `runningTier2` is true, execute the same process every tick until it
   finishes. Tier 2 is non-preemptible.
4. If a Tier 1 process is running, check `remaining > 1 && quantumLeft == 1`
   before the tick. Execute one tick, decrement `quantumLeft`, then either
   complete the process or demote it. Demotion sets `tier` to `T2`, state to
   `READY_T2`, `tier2EntryTick` and `demotionTick` to the new tick boundary, and
   reason to `RR quantum exhausted`.
5. If no process is running, poll the Tier 1 head. If Tier 1 is empty, call
   `selectHighestPriority()` on Tier 2. If both are empty, emit an `IDLE` slot
   and reset `lastExecuted`.
6. If the selected process differs from `lastExecuted`, stage a context switch
   and continue before executing.
7. Otherwise dispatch directly: set the state with `startRunning()`, set
   `lastExecuted`, and reset `quantumLeft` for Tier 1.

Each executed tick passes the demoted PID and reason through `executeTick()` so
the snapshot's demotion matrix row records the transition. `snap()` fills wait
values for `READY_T2` processes and delegates map copying to `snapshot()`.
`simulate()` ends with `finish(runtime, slots, snapshots, contextSwitches)`.

## Inputs and outputs

- Inputs: the `SimulationConfig` supplied at construction and the process specs passed to `simulate`.
- Outputs: a `SimulationResult` with compressed timeline segments, one snapshot
  per emitted tick, a demotion matrix, runtime PCBs, context-switch counts, and
  average metrics.

## Events, state, and threading

The class has no fields, so it keeps no state between calls. It mutates only
runtime copies and leaves caller-owned specs unchanged. There are no observable
properties, listeners, or events. Execution is synchronous on the calling
thread and unsynchronized.

## Invariants and edge cases

- Tier 1 is FIFO: arrivals append to the deque and only the head is selected.
- A process is demoted only after consuming a full quantum with work remaining.
- Tier 2 holds the core until completion; aging affects only the next selection.
- The running Tier 2 process is frozen at base priority in snapshot maps by the
  inherited `effectivePriorities()` helper.
- Context switches are skipped when `contextSwitch == 0` or when the same PID
  is dispatched consecutively.
- Priority ties break by earlier arrival, then by PID lexicographic order.
- `safetyLimit()` bounds the loop even for malformed inputs.

## Related files

- `src/main/java/com/duckos/model/scheduler/Scheduler.java` — superclass and shared helpers.
- `src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java` — alternative single-queue algorithm.
- `src/main/java/com/duckos/model/state/SimulationState.java` — selects this scheduler for `Algorithm.ACS`.
- `src/main/java/com/duckos/data/ProcessControlBlock.java` — runtime state mutated during simulation.
- `src/main/java/com/duckos/data/TickSnapshot.java` — per-tick record consumed by views and texts.

## Verification

- No harness source is committed. Worked traces are in `docs/testcases.md`.
