# SimulationCockpitController

> Main simulation page controller that binds telemetry, drives playback and rendering helpers, handles transport/config commands, and navigates to other pages.

## Location

`src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java`

## Dependencies

- `com.duckos.controllers.SimulationViewController` — page lifecycle interface.
- `com.duckos.enums.Algorithm`, `Preset`, `QueueEntry`, `SimulationChange`, `TelemetryRow`, `TimelineSegment` — model types.
- `com.duckos.model.state.SimulationState` — shared simulation state.
- `java.util.function.Consumer` — change listener shape.
- `javafx.beans.value.ChangeListener`, `javafx.collections.ListChangeListener` — property/list observation.
- `javafx.fxml.FXML` — FXML injection.
- `javafx.scene.canvas.Canvas`, `javafx.scene.control.Button`, `Label`, `Spinner`, `SpinnerValueFactory`, `TableView`, `javafx.scene.input.Clipboard`, `ClipboardContent`, `javafx.scene.layout.HBox`, `Region`, `StackPane`, `VBox` — injected UI types.
- `CockpitRenderer`, `CockpitPlayback` — helper classes owned by this controller (same package).

## Fields and constants

- Constants: `ICON_PAUSE = "⏸"`, `ICON_PLAY = "▶"`, `TEXT_RUN = "RUN"`, `TEXT_HALT = "HALT"`; speed bounds `SPEED_MIN = 1`, `SPEED_MAX = 8`, `SPEED_DEFAULT = 1`, `SPEED_STEP = 1`; `CSV_HEADER = "pid,type,arrival,burst,finish,wait,turnaround,response\n"`; style classes `transport-active`, `transport-idle`, `transport-redo`, `workload-selected`, `workload-idle`, `segment-selected`, `segment-idle`.
- `state` — final `SimulationState`.
- `changeListener` — `Consumer<SimulationChange>` bound to `onSimulationChanged`.
- `onShowConfig`, `onShowQueues` — navigation callbacks, default no-ops.
- `renderer`, `playback` — helper instances created in `initialize`.
- `@FXML Button algorithmAcsBtn`, `algorithmSrtfBtn`, `editParamsBtn`, `workloadTc1Btn`, `workloadTc2Btn`, `workloadCustomBtn`, `btnPrev`, `btnPlay`, `btnNext`, `btnReset`, `exportBtn`, `viewInternalsBtn`.
- `@FXML Label paramBadge`, `playIcon`, `playText`, `clockDisplay`, `clockTotal`, `throughputLabel`, `activeCoreTitle`, `activeCoreStatus`, `activeCoreDetail`, `csRemaining`, `tier1Summary`, `tier2Summary`, `demotionText`, `avgTurnaround`, `avgWaiting`, `avgResponse`, `csCost`, `csCostDetail`, `telemetryCount`, `avgTurnaroundNote`, `avgWaitingNote`, `avgResponseNote`, `optimalQLabel`, `selectedQLabel`.
- `@FXML Spinner<Integer> speedInput`; `StackPane ganttContainer`; `HBox ganttBlocks`, `timeRuler`, `legendItems`; `Region playhead`; `VBox tier1Items`, `tier2Items`; `TableView<TelemetryRow> telemetryTable`; `Canvas tradeoffCanvas`.

## API and hooks

- `public SimulationCockpitController()` — uses the `SimulationState` singleton.
- `public SimulationCockpitController(SimulationState state)` — injects a state instance.
- `@Override public void dispose()` — removes the state change listener and disposes playback.
- `public void setOnShowConfig(Runnable callback)`, `public void setOnShowQueues(Runnable callback)` — navigation callbacks set by `MainController`.
- `@FXML private void editParameters()`, `exportTelemetry()`, `initialize()`, `playPause()`, `redoStep()`, `resetSimulation()`, `selectActive()`, `selectBaseline()`, `selectCustom()`, `toggleAcs()`, `toggleSrtf()`, `undoStep()`, `viewInternals()`.
- Private helpers: `onSimulationChanged`, `setSelected`, `updateAlgorithmButtons`, `updateTransportButtons`, `updateWorkloadButtons`.

## How it works

`initialize` registers the state change listener and binds the many labels to their corresponding state text properties (clock, total time, throughput, parameter badge, active core title/status/detail, context-switch remaining, tier summaries, demotion text, averages, context-switch cost, telemetry count, average notes, and optimal/selected Q). The telemetry table's items are `state.getTelemetryRows()`. It creates a `CockpitRenderer`, gives `speedInput` an `IntegerSpinnerValueFactory` from 1 to 8 with default 1 and step 1, and creates a `CockpitPlayback` with the state, speed spinner, playhead, Gantt container, tier lists, and renderer. `CockpitPlayback` binds its ticker rate to the spinner through `PlaybackSpeed`, so this controller installs no separate speed listener.

Listeners connect state to helpers: the `running` property listener calls `playback.setRunning(running)` and `updateTransportButtons()`; the timeline-segment list and `timelineSpan` property listeners re-render the Gantt and ruler; tier-1/tier-2 list listeners call `renderer.renderQueueCards(...)`; width/height listeners on the Gantt container and trade-off canvas re-render timeline, ruler, and chart; the `tick` listener calls `playback.animateTick(old, new)`; and `canUndo`/`canRedo` listeners refresh transport buttons. `initialize` ends with one full set of render calls: button state updates, timeline, ruler, legend, queue cards, chart, and playhead.

Navigation callbacks are wired by `MainController`: `editParameters()` and `selectCustom()` invoke `onShowConfig` to open the config page, and `viewInternals()` invokes `onShowQueues` to open the queues page. Config changes are committed in that page; this controller reflects them when `SimulationChange.CONFIG` arrives. Direct configuration commands here are workload presets (`selectActive` → `applyPreset(Preset.ACTIVE)`, `selectBaseline` → `Preset.BASELINE`) and algorithm selection (`toggleAcs` → `Algorithm.ACS`, `toggleSrtf` → `Algorithm.SJF`; the SRTF-labelled button maps to the SJF enum value). Transport commands are `playPause` (toggles `state.running`), `undoStep` (`state.undo`), `redoStep` (`state.stepForward`), and `resetSimulation` (`state.resetTick`).

`exportTelemetry` builds a CSV string from `CSV_HEADER` plus each row's PID, type, arrival, burst, finish, wait, turnaround, and response, places it on the system `Clipboard`, and changes the button text to `"Copied"`. Button styling helpers set play text/icon (`RUN` with pause icon while running, `HALT` with play icon otherwise), transport active/idle classes, redo highlighting, prev-button disabled state, segment-selected/idle for the algorithm buttons, and workload-selected/idle for the preset buttons.

`onSimulationChanged` reacts by change type: `CONFIG` stops tick animations, updates buttons, and re-renders everything (timeline, ruler, legend, cards, chart, playhead); `TICK` re-renders the ruler and queue cards; `RESET` stops tick animations, updates transport buttons, re-renders the ruler and cards, and updates the playhead. `dispose` removes the change listener and calls `playback.dispose()`.

## Inputs and outputs

- Inputs: button clicks and spinner changes, `SimulationState` properties/lists and change notifications, and container resize events.
- Outputs: bound label text, themed Gantt/ruler/legend/cards/chart nodes from `CockpitRenderer`, ticker and animations from `CockpitPlayback`, state mutations from transport/config commands, clipboard CSV, and navigation callbacks.

## Events, state, and threading

Everything runs on the JavaFX Application Thread. The controller is a hub of property bindings and listeners rather than a polling loop. The playback ticker calls `state.advanceTick()`, which fires a TICK change and the tick listener that drives the playhead animation. `dispose()` is essential: without it the state change listener and the ticker would survive navigation. No new threads are created here.

## Invariants and edge cases

- Navigation callbacks default to no-ops until `MainController` sets them.
- The speed spinner is clamped to 1–8 by its value factory, and `PlaybackSpeed` independently normalizes non-positive or null values to 1.
- `CONFIG` and `RESET` stop tick animations, while a plain `TICK` does not.
- The SRTF button intentionally selects `Algorithm.SJF`, not a distinct enum value.
- `dispose()` must stop the ticker through `CockpitPlayback` to prevent further `advanceTick` calls.
- Resize listeners use the current state and are safe because rendering helpers guard null targets.

## Related files

- `src/main/java/com/duckos/controllers/cockpit/CockpitRenderer.java` — visual rendering helper created and called here.
- `src/main/java/com/duckos/controllers/cockpit/CockpitPlayback.java` — ticker and tick animation helper created and disposed here.
- `src/main/java/com/duckos/controllers/MainController.java` — loads this page and supplies navigation callbacks.
- `src/main/java/com/duckos/model/state/SimulationState.java` — source of all bound values and commands.
- `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` — defines the injected nodes and handler names.

## Verification

- `FxmlCheck`, `CommandStateCheck`, `StateCheck`.
