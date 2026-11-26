# TestCaseConfigController

> FXML controller for editing simulation parameters and workloads, committing changes into shared state, and returning to the cockpit.

## Location

`src/main/java/com/duckos/controllers/config/TestCaseConfigController.java`

## Dependencies

- `com.duckos.controllers.SimulationViewController` — lifecycle interface for page disposal.
- `com.duckos.enums.Preset`, `ProcessControlBlock`, `ProcessType`, `SimulationChange` — model and change types.
- `com.duckos.model.state.SimulationState` — shared simulation state.
- `com.duckos.theme.ThemeManager` — resolves process colors for table cells.
- `java.util.function.BiConsumer`, `Consumer` — edit-commit callback shapes.
- `javafx.beans.value.ChangeListener`, `javafx.collections.ListChangeListener` — input and list observation.
- `javafx.fxml.FXML` — FXML injection.
- `javafx.scene.control.Button`, `Label`, `TableCell`, `TableColumn`, `TableView`, `ComboBoxTableCell`, `PropertyValueFactory`, `TextFieldTableCell`, `IntegerStringConverter` — editable table setup.
- Inline fully qualified types: `javafx.scene.layout.VBox`, `javafx.scene.control.TextField`, `javafx.scene.Node`, `javafx.event.EventHandler`.

## Fields and constants

- `state` — final `SimulationState`.
- `changeListener` — `Consumer<SimulationChange>` bound to `onSimulationChanged`.
- `onApply` — `Runnable` callback invoked by `applyLaunch`; defaults to a no-op.
- `syncingInputs` — guard flag preventing text-field listeners from firing during programmatic text synchronization.
- `@FXML Button resetDefaultsBtn`, `randomizeBtn`, `applyLaunchBtn` — action buttons.
- `@FXML VBox presetBaselineBtn`, `presetActiveBtn`, `presetCustomBtn` — preset selectors.
- `@FXML TextField inputQuantum`, `inputContextSwitch`, `inputAging` — numeric configuration inputs.
- `@FXML Label agingFormulaPreview` — bound to the state's formula text.
- `@FXML TableView<ProcessControlBlock> processTable` with columns `pidCol`, `queueCol`, `typeCol`, `arrivalCol`, `burstCol`, `priorityCol`, `actionsCol`.
- No named string constants; style classes are literals such as `"preset-selected"`, `"preset-idle"`, `"table-action"`, and `"active-nav"` is not used here.

## API and hooks

- `public TestCaseConfigController()` — uses the `SimulationState` singleton.
- `public TestCaseConfigController(SimulationState state)` — injects a state instance.
- `public void setOnApply(Runnable callback)` — sets the post-apply navigation callback.
- `@FXML private void initialize()` — registers listeners, configures the table, binds the formula label, and syncs inputs and preset buttons.
- `@FXML private void selectBaseline()`, `selectActive()`, `selectCustom()` — preset selection handlers.
- `@FXML private void addProcess()`, `randomize()`, `resetDefaults()`, `applyLaunch()` — workload and commit handlers.
- `@Override public void dispose()` — removes the state change listener.
- Private helpers: `onSimulationChanged`, `configureTable`, `commitInteger`, `commitInputs`, `syncInputsFromState`, `syncPresetButtons`, `setPresetStyle`, `parse`.

## How it works

`initialize` registers `changeListener` with `state.addChangeListener`, calls `configureTable`, binds `agingFormulaPreview.textProperty()` to `state.formulaTextProperty()`, and attaches one `ChangeListener<String>` to each of the three text inputs. That listener calls `commitInputs()` only when `syncingInputs` is false. A `presetProperty` listener triggers `syncPresetButtons()`, and a `ListChangeListener` on `state.getProcesses()` refreshes the table. Finally it calls `syncInputsFromState()` and `syncPresetButtons()`.

`configureTable` makes the table editable and sets its items to `state.getProcesses()`. The PID column uses `PropertyValueFactory("pid")` with a custom cell that prefixes `"● "` and applies an inline `-fx-text-fill` from `ThemeManager.getInstance().color(process.getColorKey())`. The queue column shows `tierLabel`. The type column binds to `typeProperty()` with a `ComboBoxTableCell` over `ProcessType.types()`; committing a non-null type sets it on the row, calls `state.markCustom()`, and refreshes the table. Arrival, burst, and priority columns bind to their integer properties, use `TextFieldTableCell` with `IntegerStringConverter`, and commit through `commitInteger`, which ignores null values, applies the new value to the row, runs an after-change callback (`state.markCustom()`), and refreshes. The actions column renders a `Delete` button styled `"table-action"` that calls `state.removeProcess` on the row's process.

Config commits happen in two ways. Editing a numeric text field triggers `commitInputs()`, which parses each field with `parse(text, fallback)` (trying `Integer.parseInt(text.trim())`, returning the current state value on any exception), calls `state.setQuantum`, `state.setContextSwitch`, and `state.setAgingDivisor`, then `state.markCustom()` and `syncPresetButtons()`. `syncInputsFromState()` wraps its three `setText` calls in `syncingInputs = true/false` to avoid re-entering `commitInputs()`. Table edits commit directly to each `ProcessControlBlock` and mark the workload custom. Preset handlers call `state.applyPreset(Preset.BASELINE)` or `Preset.ACTIVE` and resync, while `selectCustom()` calls `state.markCustom()` and restyles the preset boxes with `"preset-selected"`/`"preset-idle"`.

`randomize()` calls `state.randomizeWorkload()` and refreshes; `resetDefaults()` calls `state.resetDefaults()` and resyncs everything; `addProcess()` calls `state.addProcess()`. `applyLaunch()` stops the simulation with `state.setRunning(false)` and invokes `onApply.run()`, which `MainController` wires to show the cockpit again. `onSimulationChanged` refreshes the table and syncs preset buttons for any change type. `dispose()` removes the change listener.

## Inputs and outputs

- Inputs: user edits in the text fields and editable table, preset/workload button clicks, and `SimulationChange` notifications plus property/list changes from `SimulationState`.
- Outputs: mutations of quantum, context switch, aging divisor, preset, and process list in `SimulationState`; a themed table view; and an `onApply` callback that navigates back to the simulation page.

## Events, state, and threading

The controller is completely event-driven on the JavaFX Application Thread. It registers one state change listener, three text property listeners, a preset property listener, and a process-list listener; all are removed or rendered harmless on navigation away (`dispose()` removes the state listener, and the node-bound listeners die with the FXML tree). The `syncingInputs` flag prevents a feedback loop between state synchronization and text-field listeners. No threads or animations are created here.

## Invariants and edge cases

- Text-field parsing always falls back to the current state value, so invalid input never resets configuration.
- `syncingInputs` must wrap all programmatic text updates to avoid spurious commits.
- Null table edits are ignored; non-null edits mark the workload custom.
- `onApply` is a no-op until `MainController` sets it.
- `dispose()` must be called when leaving the page to avoid duplicate state change notifications.
- Table and label updates guard against null injected nodes during partially completed initialization.

## Related files

- `src/main/java/com/duckos/controllers/MainController.java` — loads this page and wires `setOnApply`.
- `src/main/java/com/duckos/model/state/SimulationState.java` — owns all configuration values mutated here.
- `src/main/java/com/duckos/theme/ThemeManager.java` — supplies colors for PID cells.
- `src/main/resources/com/duckos/views/config/TestCaseConfig.fxml` — defines injected nodes and handler names.

## Verification

- `FxmlCheck`, `StateCheck`.
