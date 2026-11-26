# Algorithm

> Enumeration that selects which scheduling algorithm a simulation run uses.

## Location

`src/main/java/com/duckos/enums/Algorithm.java`

## Dependencies

- None. The file declares no imports and relies only on the Java language `enum` mechanism.

## Fields and constants

- `ACS` — selects the Adaptive Container Scheduler implementation.
- `SJF` — selects the preemptive Shortest Job First implementation.

## API and hooks

- Implicit `values()` and `valueOf(String)` generated for every Java enum.
- No fields, constructors with parameters, helper methods, labels, or custom `toString()`.

## How it works

`Algorithm` is a plain two-value enum. `SimulationState` holds the selected value in an `ObjectProperty<Algorithm>` named `algorithm`, defaulting to `Algorithm.ACS`, and exposes `getAlgorithm`, `setAlgorithm`, and `algorithmProperty`. The cockpit controller maps its algorithm buttons directly to `Algorithm.ACS` and `Algorithm.SJF` and updates their styling by comparing against `state.getAlgorithm()`.

When the simulation is recomputed, `SimulationState` builds a `SimulationConfig` with the current algorithm and chooses the scheduler by identity comparison: `getAlgorithm() == Algorithm.ACS` instantiates `AdaptiveContainerScheduler`, otherwise `PreemptiveSJF` is used. The value is also read by `SimulationTexts` to choose algorithm-specific explanatory text. Because the enum carries no behavior itself, all algorithm-specific behavior lives in the scheduler classes.

## Inputs and outputs

- Inputs: none; the type has no mutable state and no parsing methods.
- Outputs: one of the two enum constants, used for scheduler selection and UI state comparison.

## Events, state, and threading

The enum is immutable and stateless. Instances are safe to share between threads. No listeners are declared inside this file; observable change notification for the selected algorithm is provided by the `ObjectProperty<Algorithm>` in `SimulationState`, which notifies `SimulationChange.CONFIG` listeners.

## Invariants and edge cases

- Exactly two values exist; any value outside them is not representable without changing the enum.
- Scheduler selection uses `==`, so a `null` algorithm would fall through to the SJF branch; callers set a non-null default.
- Ordinal values are implicit (0 for `ACS`, 1 for `SJF`) and are not used as stable identifiers anywhere in the source.

## Related files

- `src/main/java/com/duckos/data/SimulationConfig.java` — stores the algorithm as part of the immutable simulation configuration.
- `src/main/java/com/duckos/model/state/SimulationState.java` — owns the observable algorithm property and scheduler selection.
- `src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java` — implementation selected by `ACS`.
- `src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java` — implementation selected by `SJF`.
- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — maps UI buttons to enum values.

## Verification

- `StateCheck` — would cover this type through the algorithm property and scheduler selection in `SimulationState`.
