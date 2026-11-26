# SimulationViewController

> Lifecycle interface that lets page controllers detach from shared simulation state when navigation moves away from them.

## Location

`src/main/java/com/duckos/controllers/SimulationViewController.java`

## Dependencies

- No imports; the interface has no dependency beyond `java.lang`.

## Fields and constants

- None. The interface declares no fields or constants.

## API and hooks

- `void dispose()` — the single method implementers use to remove listeners, stop animations, and release resources tied to `SimulationState`.

## How it works

The interface documents a page-controller lifecycle contract. `MainController` tracks the active page as a `SimulationViewController`; when `loadPage` switches views, it calls `currentPage.dispose()` before loading the next page. This prevents a hidden page from continuing to react to simulation changes or from leaking listeners registered on the singleton state. All three concrete page controllers implement it: `SimulationCockpitController` removes its change listener and disposes its playback helper; `TestCaseConfigController` and `QueueArchitectureController` remove their `SimulationChange` listeners. The interface itself contains no logic.

## Inputs and outputs

- Inputs: none; callers provide the controller instance through `MainController.loadPage`.
- Outputs: a `dispose()` call that releases page-specific listeners and animations.

## Events, state, and threading

The interface defines no events or state. `dispose()` is invoked synchronously on the JavaFX Application Thread during navigation, before the old FXML tree is replaced. Implementations are responsible for any thread-bound cleanup, such as stopping JavaFX `Timeline` objects.

## Invariants and edge cases

- Every controller that registers listeners on `SimulationState` should implement this interface so navigation cannot leak observers.
- `dispose()` must be safe to call when the page is still partially initialized; implementations rely on null checks or no-op defaults.
- Calling `dispose()` more than once is not defined by the interface; concrete implementations remove listeners and stop animations idempotently.

## Related files

- `src/main/java/com/duckos/controllers/MainController.java` — calls `dispose()` on the outgoing page.
- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — implementation that also disposes playback.
- `src/main/java/com/duckos/controllers/config/TestCaseConfigController.java` — implementation that removes a state change listener.
- `src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java` — implementation that removes a state change listener.

## Verification

- None.
