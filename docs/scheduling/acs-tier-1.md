# Adaptive Container Scheduler: Tier 1

Tier 1 is the round-robin admission and scheduling layer of the Adaptive
Container Scheduler. It lives in `AdaptiveContainerScheduler.simulate()` in
`src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java`.

## Ring structure

Tier 1 is a FIFO `ArrayDeque<ProcessControlBlock>`. Arrivals enter the ring when
`arrival <= tick`, and their state changes from `NEW` to `READY_T1`. The deque
head is the only Tier 1 candidate; a process does not need a priority value to
be selected here.

The config supplies `quantum`, which is counted with a local `quantumLeft`
value. The loop resets `quantumLeft` to the full quantum whenever a Tier 1
process starts running.

## One tick of execution

A running Tier 1 process executes one tick:

1. `remaining` is decremented.
2. A `PROCESS` slot and a `TickSnapshot` are recorded.
3. `quantumLeft` is decremented after execution.

If `remaining` reaches zero, the process completes immediately. `finishTick` is
set, state becomes `DONE`, and the pending count decreases. No demotion is
recorded for a process that finishes inside its quantum.

## Quantum exhaustion and demotion

A process is demoted when it still has work after consuming the whole quantum.
The condition in code is `remaining > 1 && quantumLeft == 1` before the tick is
executed. After execution, `quantumLeft` reaches zero and the process is moved
to Tier 2.

Demotion performs these assignments:

- `tier` becomes `T2`.
- `tier2EntryTick` becomes the current tick.
- `demotionTick` becomes the current tick.
- `demotionReason` becomes `RR quantum exhausted`.
- State becomes `READY_T2`.
- The process is appended to the Tier 2 ready list.

The tick snapshot carries the demoted PID and reason so the demotion matrix can
show the transition.

## Context switches

If the next selected process differs from `lastExecuted`, the scheduler charges
a context switch before any execution happens. The switch emits one `CS` slot
per `contextSwitch` tick and records snapshots with the switch decision. The
first Tier 1 dispatch of the simulation does not pay a switch because
`lastExecuted` is still null.

## Boundary with Tier 2

Tier 1 never chooses among demoted processes. Once a process is in `READY_T2`,
selection moves to [Tier 2](acs-tier-2.md). Aging, described in
[Tier 3](acs-tier-3.md), starts from `tier2EntryTick`.

## Where to read next

- [ACS Tier 2](acs-tier-2.md) for priority dispatch and the non-preemptive lock.
- [Test cases](../testcases.md) for traces with and without context switches.
