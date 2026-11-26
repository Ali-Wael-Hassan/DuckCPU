# Shortest-Job First scheduling

Shortest-Job First (SJF) scheduling is implemented by `PreemptiveSJF` in
`src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java`. This repository
uses the preemptive form: a running process can be replaced before it finishes
when a ready process has less remaining burst time.

## Inputs and config

The scheduler receives a `SimulationConfig` and a list of `ProcessControlBlock`
specs. From the config it uses `contextSwitch` for dispatch penalties. The
`quantum` and `agingDivisor` values are stored on the config but have no effect
on SJF dispatch. Base priority also has no effect on SJF dispatch.

Specs are never mutated. `Scheduler.runtimeCopies()` copies each spec and resets
its runtime fields before simulation starts.

## Ready set and selection

At the start of each tick, every process still in `NEW` whose arrival time is at
or before the current tick becomes `READY_T1`. The scheduler then looks for the
candidate with the smallest `remaining` value.

The current process stays selected unless another ready process has a strictly
smaller remaining time. Ties are broken by `precedes()`:

1. earlier arrival first,
2. lower PID lexicographic order when arrivals match.

This tie rule makes the result deterministic without using priority.

## Preemption and context switches

When a smaller candidate replaces the running process, the old process returns
to `READY_T1`. A context switch is charged whenever the selected PID differs
from `lastExecuted`. The scheduler emits one `CS` slot per penalty tick and uses
`TickSnapshot.empty()` for those ticks.

After the switch completes, the newly selected process executes one tick. Its
first execution tick is recorded in `firstRunTick`. When `remaining` reaches
zero, `finishTick` is set and the state becomes `DONE`.

## Output

SJF produces the same `SimulationResult` structure as ACS:

- `timeline` contains compressed `PROCESS`, `CS`, and `IDLE` segments.
- `snapshots` contain one entry per tick.
- `demotionMatrix` contains no Tier 2 data because SJF has no tiers.
- `effectivePriorities` and `tier2Waits` maps are empty in SJF snapshots.

Waiting, turnaround, and response times come from `ProcessControlBlock` and are
averaged over completed processes in `Scheduler.finish()`.

## Where to read next

- [ACS Tier 1](acs-tier-1.md) for the round-robin ring.
- [ACS Tier 2](acs-tier-2.md) for priority dispatch and core locking.
- [Test cases](../testcases.md) for the expected traces.
