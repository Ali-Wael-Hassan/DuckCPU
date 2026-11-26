# SimulationChange

> Enumeration of the change categories broadcast to simulation listeners.

## Location

`src/main/java/com/duckos/enums/SimulationChange.java`

## Dependencies

- None. The file declares no imports and uses only the Java language `enum` mechanism.

## Fields and constants

- `CONFIG` — the simulation configuration or workload changed and the simulation should be recomputed.
- `TICK` — the current simulation tick advanced.
- `RESET` — the simulation state was reset to its initial values.

## API and hooks

- Implicit `values()` and `valueOf(String)` generated for every Java enum.
- No payload, helper methods, or custom `toString()`.

## How it works

`SimulationState` maintains a list of `Consumer<SimulationChange>` listeners and exposes `addChangeListener` and `removeChangeListener`. Its private `notifyChangeListeners` iterates a `List.copyOf` snapshot of the listener list, so listeners can safely remove themselves during notification. `notifyChangeListeners(SimulationChange.CONFIG)` is called after recomputation, `notifyChangeListeners(SimulationChange.TICK)` after advancing the tick, and `notifyChangeListeners(SimulationChange.RESET)` after a reset.

Controllers register one listener each in `TestCaseConfigController`, `SimulationCockpitController`, and `QueueArchitectureController`. Each handler inspects the category to decide what to refresh: for example, the cockpit re-renders views on `TICK`, and the queue architecture view rebuilds heap and ring content. The enum carries no data; listeners read the current state from `SimulationState` when notified.

## Inputs and outputs

- Inputs: none; the enum is stateless.
- Outputs: one of three category values passed to registered consumers.

## Events, state, and threading

This enum is the event vocabulary itself. It is immutable and thread-safe. Listener registration, removal, and dispatch are implemented in `SimulationState`, not here; notifications occur synchronously on the thread that mutates the simulation state, normally the JavaFX application thread. No listeners are declared inside `SimulationChange`.

## Invariants and edge cases

- Exactly three notification categories exist; there is no listener for individual field changes.
- Notifications are synchronous and ordered by registration order because the copied list preserves insertion order.
- There is no event object carrying the previous value; handlers must query state directly.
- Passing null as a change value is possible through `notifyChangeListeners`, but no production caller does so.

## Related files

- `src/main/java/com/duckos/model/state/SimulationState.java` — owns the listener list and emits all three categories.
- `src/main/java/com/duckos/controllers/config/TestCaseConfigController.java` — consumes change notifications.
- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — consumes change notifications.
- `src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java` — consumes change notifications.

## Verification

- `CommandStateCheck` — would cover this type through listener dispatch on configuration, tick, and reset commands in `SimulationState`.
