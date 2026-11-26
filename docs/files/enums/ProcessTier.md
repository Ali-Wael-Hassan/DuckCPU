# ProcessTier

> Enumeration of the two scheduler queues; aging is described as a Tier 3 mechanism but is not a third queue.

## Location
`src/main/java/com/duckos/enums/ProcessTier.java`

## Dependencies
- None. The file declares no imports and uses only the Java language `enum` mechanism.

## Fields and constants
- `T1` — the primary round-robin queue.
- `T2` — the secondary queue governed by effective-priority aging and demotion.

## API and hooks
- Implicit `values()` and `valueOf(String)` generated for every Java enum.
- No helper methods, labels, or custom `toString()`.

## How it works
The enum's Javadoc states explicitly that aging ("Tier 3") is a priority mechanism applied to Tier 2 and is not a third queue. `ProcessControlBlock` holds a `ProcessTier` in its `tier` property, defaulting to `T1`, and `resetRuntime()` restores that default. Schedulers use identity comparisons to decide queue membership: `AdaptiveContainerScheduler` sets `ProcessTier.T2` when a process is demoted, and `Scheduler.effectivePriorities` computes aging values only for processes whose tier is `T2`. `Scheduler.snapshot` determines Tier 1 versus Tier 2 PID lists from `ProcessState` rather than from `ProcessTier` directly, but the two remain consistent because the schedulers set both fields together.

## Inputs and outputs
- Inputs: none; the enum carries no data.
- Outputs: constants used in tier properties and comparisons.

## Events, state, and threading
`ProcessTier` is immutable and thread-safe. No listeners are declared here; changes to a process's tier are observable through `ProcessControlBlock.tierProperty()`.

## Invariants and edge cases
- Only two queue tiers exist; the "Tier 3" mentioned in the documentation is conceptual aging, not an enum value.
- There is no tier `null` handling in the schedulers; `setTier` accepts null but comparisons against `T1`/`T2` would fail to match it.
- Tier labels shown in the UI are separate display strings (`ProcessControlBlock.tierLabel`), not derived from this enum.

## Related files
- `src/main/java/com/duckos/data/ProcessControlBlock.java` — stores the tier property and resets it to `T1`.
- `src/main/java/com/duckos/enums/ProcessState.java` — pairs ready/running states with each tier.
- `src/main/java/com/duckos/model/scheduler/Scheduler.java` — computes effective priorities only for `T2` processes.
- `src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java` — performs demotion into `T2`.

## Verification
- `StateCheck` — would cover this type through tier transitions in runtime process state.
