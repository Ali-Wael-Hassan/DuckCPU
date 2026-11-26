# Adaptive Container Scheduler: Tier 3

Tier 3 is not a third queue in this implementation. The `ProcessTier` enum has
only `T1` and `T2`. The name "Tier 3" is shorthand for the aging mechanism that
raises the effective priority of Tier 2 waiters. It is a priority rule applied
inside Tier 2, not a separate ready list and not a third process state.

## Aging formula

The scheduler computes an effective priority for each waiting Tier 2 process:

```text
wait = max(0, tick - tier2EntryTick)
P_eff = basePriority - floor(wait / max(1, agingDivisor))
```

Lower effective priority wins. `agingDivisor` defaults to 4 in `SimulationState`,
and `SimulationConfig` clamps it to at least 1. A wait of four ticks with the
default divisor improves the effective priority by one.

`AdaptiveContainerScheduler.agedPriority()` uses this formula for Tier 2
dispatch. `Scheduler.effectivePriorities()` uses the same arithmetic when
building snapshots, except that it freezes a `RUNNING_T2` process at its base
priority for display.

## What aging can and cannot do

Aging changes which Tier 2 waiter is selected next. It does not preempt a Tier 2
process that is already running, because Tier 2 holds the core until completion.
It does not apply to Tier 1 processes, and it does not change a process's base
priority.

The effective value is computed from `tier2EntryTick`, which is set when the
process is demoted from Tier 1. Waiting before demotion does not count toward
Tier 2 aging.

## Worked decisions from test case 2

Test case 2 uses `agingDivisor = 4`, with base priorities P1 = 4, P2 = 2, and
P3 = 3.

At T11, P2 has waited from T7 to T11, so its effective priority is
`2 - floor(4 / 4) = 1`. P1 has waited from T3 to T11, so its effective priority
is `4 - floor(8 / 4) = 2`. P2 is selected.

At T15, P2 has completed. P1 has waited from T3 to T15, giving
`4 - floor(12 / 4) = 1`. P3 has waited from T11 to T15, giving
`3 - floor(4 / 4) = 2`. P1 is selected.

These decisions match the expected timeline in [Test cases](../testcases.md).

## Why no Tier 3 file exists

There is no `ProcessTier.T3`, no Tier 3 queue, and no Tier 3 scheduler class.
The docs page exists to name the mechanism and to prevent readers from looking
for code that is intentionally absent. Search for `agedPriority` and
`effectivePriorities` to find the real implementation.

## Where to read next

- [ACS Tier 2](acs-tier-2.md) for the dispatch loop and core lock.
- [Scheduler contract](../scheduler-contract.md) for snapshot construction.
