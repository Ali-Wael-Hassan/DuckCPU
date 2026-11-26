# SimulationConfig

> Immutable record holding the parameters passed to a scheduler run.

## Location

`src/main/java/com/duckos/data/SimulationConfig.java`

## Dependencies

- `Algorithm` — the selected scheduling algorithm.

## Fields and constants

- `Algorithm algorithm` — selects `ACS` or `SJF` scheduling.
- `int quantum` — time slice length for Tier 1, normalized to at least `1`.
- `int contextSwitch` — ticks charged per context switch, normalized to at least `0`.
- `int agingDivisor` — divisor controlling the rate of Tier 2 aging, normalized to at least `1`.

## API and hooks

- Canonical constructor `SimulationConfig(Algorithm algorithm, int quantum, int contextSwitch, int agingDivisor)` with a compact constructor body that clamps the three integers.
- Record accessors `algorithm()`, `quantum()`, `contextSwitch()`, and `agingDivisor()`.
- Compiler-generated `equals`, `hashCode`, and `toString` covering all four components.

## How it works

The compact constructor normalizes invalid values before the record fields are assigned: any `quantum < 1` becomes `1`, any `contextSwitch < 0` becomes `0`, and any `agingDivisor < 1` becomes `1`. The `algorithm` component is stored as given; no null check is performed.

`SimulationState.recompute` constructs a `SimulationConfig` from its observable properties (`algorithm`, `quantum`, `contextSwitch`, and `agingDivisor`) and passes it to a new scheduler instance. `Scheduler` stores the config in a protected final field and uses `config.quantum()`, `config.contextSwitch()`, and `config.agingDivisor()` when building tick slots, computing the safety limit, and calculating effective priorities. `AdaptiveContainerScheduler` and `PreemptiveSJF` receive it through their constructors.

Because it is a record with only primitive and enum components, instances are value-like and safe to pass between the UI state and scheduler code without copying.

## Inputs and outputs

- Inputs: the four constructor components, three of which are clamped.
- Outputs: immutable accessor values used by schedulers and tick-slot generation.

## Events, state, and threading

`SimulationConfig` is immutable and thread-safe. It has no properties, listeners, or event hooks. Changes to the corresponding UI values occur in `SimulationState`, which creates a new config on recomputation.

## Invariants and edge cases

- `quantum >= 1`, `contextSwitch >= 0`, and `agingDivisor >= 1` always hold for successfully constructed instances.
- A null `algorithm` is stored unchanged and would affect scheduler selection in `SimulationState`.
- The compact constructor reassigns parameters rather than fields; this is the standard Java record mechanism.
- Equality is structural across all four components, which makes configs suitable as map keys if needed.

## Related files

- `src/main/java/com/duckos/enums/Algorithm.java` — algorithm component type.
- `src/main/java/com/duckos/model/state/SimulationState.java` — builds configs from observable properties.
- `src/main/java/com/duckos/model/scheduler/Scheduler.java` — consumes config values in shared scheduling logic.
- `src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java` — ACS implementation using the config.
- `src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java` — SJF implementation using the config.

## Verification

- `StateCheck` — would cover this type through `SimulationState.recompute` and scheduler configuration.
