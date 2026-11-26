# Adaptive Container Scheduler: Tier 2

Tier 2 is the priority queue and execution lock of the Adaptive Container
Scheduler. It receives processes demoted from [Tier 1](acs-tier-1.md) and runs
each selected process to completion.

## Queue state and entry

A process enters Tier 2 with state `READY_T2`. The scheduler records
`tier2EntryTick`, which is the start of its aging wait. The process remains in a
local `List<ProcessControlBlock> tier2` until it is selected.

Tier 2 is not a FIFO queue. Selection uses effective priority, described in
[Tier 3](acs-tier-3.md).

## Dispatch selection

When Tier 1 is empty and no process is running, the scheduler calls
`selectHighestPriority(tier2, tick)`. It computes `agedPriority()` for every
waiter and picks the lowest value. Lower numeric priority wins.

Ties break with `isBefore()`:

1. earlier arrival first,
2. lower PID lexicographic order when arrivals match.

The chosen process is removed from the Tier 2 list before dispatch.

## Non-preemptive execution

Dispatching a Tier 2 process sets the local `runningTier2` flag. While that flag
is true, the same process executes every tick without preemption, even if
another Tier 2 waiter has gained a better effective priority in the meantime.

On each tick the scheduler records a `PROCESS` slot and snapshot. When
`remaining` reaches zero, `complete()` sets `finishTick`, changes the state to
`DONE`, clears `running`, clears `runningTier2`, and decrements `pending`.

## Context switches

A context switch is charged whenever the next candidate differs from
`lastExecuted`. This includes switches into Tier 2 and switches from one Tier 2
process to another after the first one finishes. The switch emits `CS` slots for
`contextSwitch` ticks before the selected process starts.

## Display priority versus dispatch priority

Dispatch always uses `agedPriority(process, tick)`, so an aging waiter keeps
gaining priority while it waits. The snapshot map produced by
`Scheduler.effectivePriorities()` freezes a `RUNNING_T2` process at its base
priority for display. This means the dispatch decision and the queue-card
display can differ for the process currently holding the core.

The current UI also reads final runtime values for some fields because
`TickSnapshot` does not carry per-tick remaining or slice-used maps. That is a
display-data limitation, not a scheduling difference.

## Where to read next

- [Tier 3 aging](acs-tier-3.md) for the priority formula and dispatch examples.
- [Test cases](../testcases.md) for the expected aging decisions.
