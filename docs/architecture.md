# Architecture

## Overview

DuckOS is organized as a JavaFX front end over a non-JavaFX scheduling model.
The UI never runs the schedulers directly. Instead, it mutates a shared
`SimulationState`, which rebuilds a `SimulationResult`, derives observable
projections, and notifies controllers. Controllers bind those observables to
FXML controls and delegate drawing to small helper classes.

The major layers are:

| Layer            | Files                                                                                                               | Responsibility                                                       |
| ---------------- | ------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------- |
| Entry and shell  | `App`, `MainController`, `MainLayout.fxml`                                                                          | Start JavaFX, attach theme, host the three pages.                    |
| Page controllers | `SimulationCockpitController`, `TestCaseConfigController`, `QueueArchitectureController`                            | Bind model properties, handle FXML actions, navigate between pages.  |
| Cockpit helpers  | `CockpitRenderer`, `CockpitPlayback`                                                                                | Draw timeline/legend/queues/chart; own ticker and animations.        |
| State facade     | `SimulationState`, `SimulationViews`, `SimulationTexts`, `SimulationQueries`                                        | Hold config, recompute results, expose observable lists and text.    |
| Scheduling model | `Scheduler`, `AdaptiveContainerScheduler`, `PreemptiveSJF`                                                          | Turn process specs plus config into a complete result.               |
| Data and enums   | `Algorithm`, `Preset`, `ProcessControlBlock`, `SimulationConfig`, `SimulationResult`, `TickSnapshot`, and row types | Carry values between layers.                                         |
| Theme            | `ThemeManager`, `ThemeMode`, palette package, `theme-template.css`, `themes.json`                                   | Resolve palettes, generate CSS, expose colors to canvas/inline code. |

## Startup

1. `App.start()` obtains the `SimulationState` singleton.
2. It constructs `MainController` with that state and loads `MainLayout.fxml` through `MainController.createLoader()`.
3. A `Scene` is created at 1440x900.
4. `ThemeManager.getInstance().attachScene(scene)` loads palettes, writes generated CSS, and attaches it to the scene.
5. `MainController.initialize()` binds the shell clock, algorithm chip, and theme button label, then loads the simulation cockpit page.

`MainController` owns page switching. Each navigation action calls `loadPage()`,
which disposes the current `SimulationViewController`, loads the new FXML with
an explicit controller instance, swaps the root into `contentArea`, and marks
the matching navigation buttons active.

## Configuration to simulation

The config page owns the canonical process list: `SimulationState.processes`,
an `ObservableList<ProcessControlBlock>`. Adding, removing, randomizing, or
applying a preset eventually changes that list or the numeric parameters.

`SimulationState` installs listeners on:

- `processes` (list changes)
- `algorithm`
- `quantum`
- `contextSwitch`
- `agingDivisor`

Each listener calls `recompute()`. `recompute()` performs these steps:

1. Build a `SimulationConfig` from `algorithm`, `quantum`, `contextSwitch`, and `agingDivisor`.
2. Choose `AdaptiveContainerScheduler` for `Algorithm.ACS`, or `PreemptiveSJF` for `Algorithm.SJF`.
3. Call `scheduler.simulate(new ArrayList<>(processes))`.
4. Pass the result to `SimulationViews.updateStatic(result, maxTick)`.
5. Pass the state to `SimulationTexts.updateMetrics(state)`.
6. Refresh tick-bound views.
7. When not initializing, clear tick history and notify `SimulationChange.CONFIG` listeners.

The scheduler receives only a config and process specs. It makes runtime copies
with `runtimeCopies()`, so the canonical specs in `SimulationState` are not
mutated by simulation.

## Scheduler result assembly

Both schedulers produce a list of per-tick `TickSlot` values and a list of
`TickSnapshot` values. `Scheduler.finish()` converts those into a
`SimulationResult`:

- `compress()` merges adjacent slots with the same `kind`, `pid`, and `detail` into `TimelineSegment` values.
- Each snapshot becomes a `DemotionMatrixRow` via `DemotionMatrixRow::from`.
- `contextSwitchTicks` counts slots whose kind is `CS`.
- Averages are computed only over processes with `finishTick >= 0`; the divisor is `max(1, completed)`.

`SimulationViews.updateStatic()` then copies `result.timeline()` into
`timelineSegments`. If the simulation ends before `maxTick`, it appends a
`FUTURE` segment so the ruler still spans the configured horizon. It also
builds `telemetryRows` and `demotionRows`, and sets `timelineSpan` to
`max(maxTick, result.totalTicks())`.

## Tick projection and playback

`SimulationState` keeps `tick`, `maxTick`, and `running` properties. Tick
movement goes through `applyTick()` or `applyTickWithHistory()`:

- `applyTick()` clamps to `[0, max(maxTick, timelineSpan)]`.
- `applyTickWithHistory()` pushes the old tick onto `undoStack`, clears `redoStack`, then applies the new tick.
- `undo()` and `redo()` move values between the two stacks and call `applyTick()` directly.
- `advanceTick()` stops playback when the limit is reached.

The tick listener in `SimulationState` calls `refreshTickViews()` and emits
`SimulationChange.TICK`. `refreshTickViews()` performs two updates:

- `SimulationTexts.update(state)` recomputes all bound labels, including active core status.
- `SimulationViews.updateTick(state)` looks up the snapshot for the current tick and rebuilds ring slots, Tier 1 cards, Tier 2 cards, heap entries, and PCB rows.

`SimulationQueries.snapshotAt()` clamps the tick into the snapshot list, so
views always receive a valid snapshot when one exists.

`CockpitPlayback` owns a JavaFX `Timeline` ticker with a fixed 1000 ms key frame.
Each cycle calls `state.advanceTick()`. `ticker.rateProperty()` is bound to the
speed spinner through `PlaybackSpeed`, so changing speed retimes the existing
ticker without rebuilding it or resetting elapsed time. The controller listens
to `state.tickProperty()` and calls `playback.animateTick(from, to)`, which
animates the playhead horizontally and pulses the queue cards. The renderer owns
the playhead coordinate function: `x = TICK_WIDTH * tick`.

## Cockpit rendering

`SimulationCockpitController.initialize()` binds text properties, registers
listeners, creates `CockpitRenderer` and `CockpitPlayback`, and performs the
initial renders. It listens to:

- `timelineSegments` and `timelineSpan` — redraw ruler and Gantt.
- `tier1Entries` and `tier2Entries` — redraw queue cards.
- `ganttContainer` and `tradeoffCanvas` size properties — redraw geometry and canvas chart.
- `tick` — animate playhead and queue pulse.
- `canUndo` and `canRedo` — update transport buttons.
- simulation change notifications — redraw the relevant subsets for `CONFIG`, `TICK`, and `RESET`.

`CockpitRenderer` is stateless except for its `SimulationState` reference. It
draws the ruler, legend, Gantt blocks, playhead, queue cards, and trade-off
curve. The Gantt is a horizontal expanding `HBox`; it never creates vertical
rows and never shrinks to fit. See [Gantt implementation](gantt.md).

Telemetry export uses `SimulationCockpitController.exportTelemetry()`, which
serializes `state.getTelemetryRows()` to CSV and places it on the system
clipboard. Process type is included in the CSV and telemetry table.

## Theme pipeline

`ThemeManager` is a singleton with four modes in `ThemeMode` order:
`SYSTEM`, `SYSTEM_PALETTE`, `LIGHT`, `DARK`. `MainController.toggleTheme()` calls
`cycle()`.

On `apply()`, `ThemeManager` uses cached detection data, substitutes palette
values for `{{placeholder}}` tokens in `theme-template.css`, writes the result
to a temporary CSS file, and sets that file as the scene's only stylesheet. It
skips the write and stylesheet swap when generated text is unchanged.
`color(key)` and `paint(key)` expose the same palette to inline styles and
canvas drawing.

`SYSTEM_PALETTE` mode uses `PaletteSources`, `PalettePaths`, and
`PaletteAssembler` to read Noctalia or Stylix configuration and derive the full
semantic palette. A daemon watcher and a single-thread refresh executor run
detection and palette loading off the JavaFX thread; `refreshSystemState()` is
synchronized and publishes only changed snapshots. `queueApply()` coalesces
resulting UI work into one `Platform.runLater(this::apply)`. See
[Theme pipeline](theme.md).

## Threading and lifecycle

- Model mutation, controller handlers, JavaFX bindings, and rendering are expected to run on the JavaFX application thread.
- `CockpitPlayback` animations run on the JavaFX animation system; `dispose()` stops the ticker and active animations.
- `MainController.loadPage()` disposes `SimulationViewController` pages before replacing them, which removes change listeners and stops playback.
- `ThemeManager` owns the only long-lived background threads: a daemon watcher and a single daemon refresh executor. Detection and palette loading stay off the JavaFX thread; UI work is coalesced back with `Platform.runLater`.

## Important invariants

- `SimulationState` is the only source of truth for configuration and derived views.
- Schedulers do not hold JavaFX types and do not mutate the caller's process specs.
- All projections come from the latest `SimulationResult` and current tick; views do not keep private simulation state.
- Gantt ruler labels and segment starts share a 64-pixel tick coordinate system.
- Palette colors live in JSON or are derived at runtime; Java sources use semantic keys rather than hardcoded hex values.
