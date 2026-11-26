# ProcessState

> Enumeration of the lifecycle states a process can occupy during a simulation.

## Location

`src/main/java/com/duckos/enums/ProcessState.java`

## Dependencies

- None. The file declares no imports and uses only the Java language `enum` mechanism.

## Fields and constants

- `NEW` — process has not reached its arrival tick yet.
- `READY_T1` — process is queued in Tier 1.
- `READY_T2` — process is queued in Tier 2.
- `RUNNING_T1` — process currently holds the CPU while in Tier 1.
- `RUNNING_T2` — process currently holds the CPU while in Tier 2.
- `DONE` — process has completed its burst.

## API and hooks

- Implicit `values()` and `valueOf(String)` generated for every Java enum.
- No helper methods, labels, or custom `toString()`.

## How it works

`ProcessState` is stored in the `ObjectProperty<ProcessState> state` of `ProcessControlBlock`, defaulting to `NEW`, and in the `states` map of each `TickSnapshot`. Both schedulers drive transitions by setting the property on runtime copies: `NEW` becomes `READY_T1` when `arrival <= tick`; the running process switches between `RUNNING_T1` and `RUNNING_T2`; a process completing its burst becomes `DONE`; and `AdaptiveContainerScheduler` moves a process to `READY_T2` on demotion.

`Scheduler.snapshot` classifies each process by state to populate the snapshot lists: `READY_T1` and `RUNNING_T1` contribute to `tier1Pids`, while `READY_T2` and `RUNNING_T2` contribute to `tier2Pids`. `SimulationViews` reads `snapshot.states()` and uses `name()` as the PCB table's state text, falling back to `NEW` when no snapshot exists. `SimulationTexts` compares the state of the running PID to `RUNNING_T2` to choose Tier 2-specific wording. The simulation termination check used by both schedulers is that every runtime process is `DONE`.

## Inputs and outputs

- Inputs: none; the enum has no state.
- Outputs: constants used as state values, as map values in `TickSnapshot`, and as text via `name()`.

## Events, state, and threading

The enum is immutable and safe to share across threads. No listeners are declared in this file; observable state changes occur through the `ProcessControlBlock.stateProperty()` that holds the value.

## Invariants and edge cases

- Each tier has a distinct ready and running state; there is no single generic `READY` or `RUNNING` value.
- There are no transitions encoded in the enum; schedulers are responsible for valid sequences.
- `setState` on `ProcessControlBlock` does not reject null, so downstream code such as `name()` assumes non-null values supplied by the schedulers and views.

## Related files

- `src/main/java/com/duckos/data/ProcessControlBlock.java` — holds the state as an observable property.
- `src/main/java/com/duckos/data/TickSnapshot.java` — records per-process states for a tick.
- `src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java` — drives tier-aware transitions.
- `src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java` — drives Tier 1-only transitions.
- `src/main/java/com/duckos/model/state/SimulationViews.java` — renders state names in the PCB table.

## Verification

- `StateCheck` — would cover this type through scheduler transitions and snapshot states.
