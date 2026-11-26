# CockpitPlayback

> Package-private helper that owns the cockpit's repeating ticker and the playhead/queue-card animations triggered by each tick.

## Location

`src/main/java/com/duckos/controllers/cockpit/CockpitPlayback.java`

## Dependencies

- `com.duckos.model.state.SimulationState` — ticker target and running/speed state.
- `javafx.animation.Animation`, `FadeTransition`, `Interpolator`, `KeyFrame`, `KeyValue`, `ParallelTransition`, `Timeline`, `TranslateTransition` — ticker and tick animations.
- `javafx.scene.control.Spinner` — speed value source.
- `javafx.scene.layout.Region`, `StackPane`, `VBox` — animated nodes.
- `javafx.util.Duration` — animation timing.
- `CockpitRenderer` — supplies `playheadX` coordinate math.
- `PlaybackSpeed` — normalizes spinner values into animation rates.

## Fields and constants

- `BASE_TICK_MILLIS = 1000` — base interval between simulated ticks.
- `MIN_MOTION_MILLIS = 80`, `MAX_MOTION_MILLIS = 260` — bounds on tick animation duration.
- `MOTION_SPEED_FACTOR = 0.6` — scales the base interval to derive motion duration.
- `PULSE_FROM_OPACITY = 0.45`, `PULSE_FROM_Y = 6` — starting values for the queue-card pulse.
- `state`, `speedInput`, `playhead`, `ganttContainer`, `tier1Items`, `tier2Items`, `renderer` — constructor-injected collaborators.
- `ticker` — indefinite `Timeline` driving `state.advanceTick()`; its rate is bound to the speed spinner.
- `playheadMotion` — current playhead `Timeline`.
- `queuePulse` — current `ParallelTransition` over both queue boxes.

## API and hooks

- `CockpitPlayback(SimulationState state, Spinner<Integer> speedInput, Region playhead, StackPane ganttContainer, VBox tier1Items, VBox tier2Items, CockpitRenderer renderer)` — stores collaborators and creates the initial ticker.
- `void setRunning(boolean running)` — plays or pauses the ticker.
- `void animateTick(int from, int to)` — animates the playhead and pulses the queue cards for a tick transition.
- `void stopTickAnimations()` — stops and clears playhead motion and queue pulse.
- `void dispose()` — stops the ticker and all animations.
- Private helpers: `createTicker()`, `currentSpeed()`, `pulseQueueCards(Duration motion)`.

## How it works

The constructor creates the ticker through `createTicker`, which builds a `Timeline` with a single `KeyFrame` at `Duration.millis(BASE_TICK_MILLIS)` whose event handler calls `state.advanceTick()`. Its cycle count is `Animation.INDEFINITE`. The constructor then binds `ticker.rateProperty()` to `PlaybackSpeed.rateBinding(speedInput.valueProperty())` when a spinner is present, so the key-frame duration stays fixed at 1000 ms while the animation rate follows the spinner. Changing speed retimes the existing ticker immediately without stopping it, rebuilding it, or resetting elapsed time. `PlaybackSpeed.normalize` maps null, zero, and negative values to `1`.

`setRunning(true)` calls `ticker.play()` and `setRunning(false)` calls `ticker.pause()`, preserving the ticker's elapsed position across pauses. `currentSpeed` uses the same normalization for tick animation duration, so motion timing follows the displayed speed even though the ticker itself uses a rate binding.

`animateTick(from, to)` returns early if the playhead or Gantt container is null. It obtains `startX` and `endX` from `renderer.playheadX(...)`, which scales tick values by `TICK_WIDTH`. Motion duration is `BASE_TICK_MILLIS / currentSpeed() * 0.6` clamped to 80–260 ms. Any previous playhead motion is stopped, the playhead is snapped to `startX`, and a new `Timeline` interpolates `translateXProperty` from `startX` to `endX` with `Interpolator.EASE_BOTH`. It plays that animation and then calls `pulseQueueCards(motion)`.

`pulseQueueCards` stops any previous queue pulse, creates `FadeTransition`s on `tier1Items` and `tier2Items` from opacity 0.45 to 1, and `TranslateTransition`s on the same boxes from Y = 6 to Y = 0, all using the computed motion duration. The four transitions are combined in a `ParallelTransition` and played together, producing a simultaneous lift-and-fade pulse. `stopTickAnimations` stops and nulls both `playheadMotion` and `queuePulse` but leaves the ticker alone; `dispose` stops the ticker and then calls `stopTickAnimations`.

## Inputs and outputs

- Inputs: the `SimulationState.running` flag from the controller, spinner speed values, and tick transition values passed to `animateTick`.
- Outputs: repeated `state.advanceTick()` calls, playhead translate-X animation, and fade/translate pulses on both queue boxes.

## Events, state, and threading

JavaFX `Timeline` and `Transition` objects run on the JavaFX Application Thread. The ticker's key-frame handler is the only producer of ticks; the controller's tick listener calls back into `animateTick`, so each `advanceTick` results in a new animation. The rate binding observes the spinner property and updates the live ticker without another listener. All animations are replaced rather than accumulated: prior playhead motion and queue pulses are stopped before new ones start. `dispose()` is invoked by the controller when the page is left; it stops the ticker, unbinds its rate, and stops all tick animations.

## Invariants and edge cases

- Speed is always at least 1, so tick intervals never divide by zero or run backwards.
- Motion duration is bounded between 80 and 260 ms regardless of speed.
- Speed changes retime the same ticker through `rateProperty()` and do not reset its elapsed time.
- `setRunning(false)` pauses rather than destroys the ticker, so resuming continues the current interval.
- `animateTick` does nothing without both a playhead and a Gantt container.
- `stopTickAnimations` does not stop the ticker; only `dispose` stops everything.
- Playhead movement follows `CockpitRenderer.playheadX`, i.e. x-only positioning.

## Related files

- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — creates/disposes this helper and drives it from property and tick listeners.
- `src/main/java/com/duckos/controllers/cockpit/PlaybackSpeed.java` — maps the spinner value to the ticker's animation rate.
- `src/main/java/com/duckos/controllers/cockpit/CockpitRenderer.java` — supplies tick-to-x conversion for the playhead.
- `src/main/java/com/duckos/model/state/SimulationState.java` — receives `advanceTick` calls and publishes ticks/running state.

## Verification

- `StateCheck`, `CommandStateCheck`.
