# Scheduler contract

## Boundary

`Scheduler` is a standalone abstract class in
`src/main/java/com/duckos/model/scheduler/Scheduler.java`. It has no JavaFX
dependency and does not know about `SimulationState`. A caller supplies:

- a `SimulationConfig` at construction time,
- a `List<ProcessControlBlock>` of process specs to `simulate()`.

It returns one complete `SimulationResult`. The caller's specs are not mutated;
implementations call `runtimeCopies()`, which copies each spec with
`ProcessControlBlock.copy()` and then `resetRuntime()`.

## Detailed guides

- [Shortest-Job First](scheduling/sjf.md) — preemptive shortest-remaining-time dispatch.
- [ACS Tier 1](scheduling/acs-tier-1.md) — round-robin ring and quantum exhaustion.
- [ACS Tier 2](scheduling/acs-tier-2.md) — priority dispatch and the non-preemptive core lock.
- [ACS Tier 3](scheduling/acs-tier-3.md) — aging on Tier 2 waiters.
- [Test cases](testcases.md) — expected ACS timelines and metrics.

## Public contract

```java
protected Scheduler(SimulationConfig config)

public abstract SimulationResult simulate(List<ProcessControlBlock> specs)
```

`config` is stored in a protected final field and holds `algorithm`, `quantum`,
`contextSwitch`, and `agingDivisor`.

## Shared helpers

### `TickSlot`

A protected record:

```java
TickSlot(int tick, String kind, String pid, String detail, String colorKey)
```

It represents one execution tick before compression. Kinds are `PROCESS`, `CS`,
and `IDLE`. Color keys are the process's key, `ERROR` for context switches, and
`SURFACE` for idle ticks.

### Slot factories

- `processSlot(tick, process, remaining)` sets kind `PROCESS`, pid from the process, detail `arr <arrival>τ · <type label> · rem <remaining>τ`, and the process color key.
- `contextSwitchSlot(tick, from, to)` sets kind `CS`, pid `CS`, detail `Switch <from> → <to>`, and color key `ERROR`.
- `idleSlot(tick)` sets kind `IDLE`, pid `IDLE`, detail `No ready process`, and color key `SURFACE`.

### `safetyLimit()`

```text
(burstSum + 1) * (contextSwitch + quantum + 2) + maxArrival + 64
```

This bounds the simulation loop so a bad configuration cannot spin forever.
It is intentionally generous enough to include arrivals, context switches, and
demotion overhead.

### `effectivePriorities()`

Only Tier 2 processes are included. For a waiting Tier 2 process:

```text
P_eff = basePriority - floor(wait / max(1, agingDivisor))
wait = tick - tier2EntryTick   (or 0 if entry tick is negative)
```

A Tier 2 process in `RUNNING_T2` is frozen at its base priority so the running
process does not appear to keep gaining priority while it holds the core.

### `snapshot()`

Builds a `TickSnapshot` from the runtime list:

- Tier 1 PIDs: states `READY_T1` or `RUNNING_T1`.
- Tier 2 PIDs: states `READY_T2` or `RUNNING_T2`.
- State map: PID to `ProcessState`.
- Copies demotion PID, reason, decision, effective priorities, Tier 2 waits, and states with `List.copyOf()` / `Map.copyOf()`.

### `finish()`

Converts per-tick data to `SimulationResult`:

- `compress(slots)` merges adjacent slots with equal `kind`, `pid`, and `detail` into a `TimelineSegment(first.tick, end - first.tick, ...)`.
- `snapshots.stream().map(DemotionMatrixRow::from)` builds the demotion matrix.
- `csTicks` counts `CS` slots.
- `contextSwitches` counts dispatch changes reported by the implementation.
- `totalTicks` is `slots.size()`.
- Waiting, turnaround, and response averages include only completed processes; divisor is `max(1, completed)`.

## AdaptiveContainerScheduler

`AdaptiveContainerScheduler` implements two tiers. The detailed walkthroughs
are [Tier 1](scheduling/acs-tier-1.md), [Tier 2](scheduling/acs-tier-2.md), and
[Tier 3](scheduling/acs-tier-3.md).

### Tier 1

- Arrivals enter as `READY_T1` and are appended to a FIFO `ArrayDeque`.
- The head of the deque is the candidate.
- Each executed tick decrements `remaining`. A local `quantumLeft` value counts
  down from `config.quantum()`; the `sliceUsed` field on the process is not used
  for dispatch.
- A process is demoted only when it still has work after the last quantum tick.
  The code checks `remaining > 1 && quantumLeft == 1` before the tick. It then
  moves the process to `READY_T2`, sets `tier2EntryTick` and `demotionTick`, sets
  `tier` to `T2`, and stores reason `RR quantum exhausted`.

### Tier 2

- `selectHighestPriority()` chooses the waiter with the smallest value from
  `agedPriority()`.
- Ties break with `isBefore()`: earlier arrival first, then PID lexicographic
  order. `tier2EntryTick` is not a tie-breaker.
- Dispatching a Tier 2 process sets the `runningTier2` boolean. While it is
  true, the same process runs to completion; Tier 2 is not preemptible.
- The running Tier 2 process is frozen at its base priority in snapshot maps by
  `effectivePriorities()`, even though dispatch aging used the live value.
- On completion, `finishTick` and `DONE` are set, and `running` and
  `runningTier2` are cleared.

### Context switches

If the selected process differs from `lastExecuted`, the scheduler stages a
`switchTarget` and emits `config.contextSwitch()` consecutive `CS` slots and
snapshots before the target executes. `contextSwitches` increments once per
dispatch change, while `csTicks` counts the individual penalty ticks. A
zero-length switch completes on the next loop iteration.

### Idle

When no Tier 1 candidate, Tier 2 waiter, or running process exists, it emits an
`IDLE` slot and an empty-style snapshot with decision `No process ready`.

## PreemptiveSJF

`PreemptiveSJF` implements shortest remaining time first. The full guide is
[Shortest-Job First](scheduling/sjf.md).

- Arrivals become `READY_T1`.
- Selection starts with the current process if it still has remaining time.
- Any ready process with smaller remaining time replaces it. `precedes()`
  compares remaining time first, then arrival, then PID.
- A newly selected shorter process preempts the previous one; the previous
  process returns to `READY_T1`.
- Context switches follow the same `lastExecuted` rule as ACS, using
  `TickSnapshot.empty()` for CS and IDLE snapshots.
- The first execution tick sets `firstRunTick`; finishing sets `finishTick`,
  `DONE`, and clears `running`.

SJF has no tiers, demotions, or aging map. Its snapshots use `Map.of()` for effective priorities and Tier 2 waits.

## Integration with state

`SimulationState.recompute()` selects the implementation and stores the result.
The scheduler itself never updates UI state. `SimulationViews` and
`SimulationTexts` derive all observable data from the returned result and the
current tick.

See [Architecture](architecture.md) for the full recompute pipeline and
[SimulationState](files/model/state/SimulationState.md) for listener and tick
history details.
