# QueueArchitectureController

> FXML controller that visualizes scheduler internals: ring slots, heap cards, PCB rows, the demotion matrix, and related state text.

## Location

`src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java`

## Dependencies

- `com.duckos.controllers.SimulationViewController` — page lifecycle interface.
- `com.duckos.data.DemotionMatrixRow`, `HeapEntry`, `PcbRow`, `QueueEntry`, `SimulationChange` — row and entry types.
- `com.duckos.model.state.SimulationState` — shared simulation state and text properties.
- `java.util.function.Consumer` — change listener shape.
- `javafx.collections.ListChangeListener` — ring/heap observation.
- `javafx.fxml.FXML` — FXML injection.
- `javafx.geometry.Pos`, `javafx.scene.control.Button`, `Label`, `TableColumn`, `TableRow`, `TableView`, `PropertyValueFactory`, `javafx.scene.layout.HBox`, `VBox` — UI construction.

## Fields and constants

- `state` — final `SimulationState`.
- `changeListener` — `Consumer<SimulationChange>` bound to `onSimulationChanged`.
- `onBack` — `Runnable` invoked by `goBack`; defaults to a no-op.
- `@FXML Button backBtn` and labels `algorithmModeLabel`, `cycleLabel`, `activeLockLabel`, `t1SaturationLabel`, `sliceRegisterLabel`, `agingDecayLabel`, `watchdogLabel`, `nextPopLabel`, `nextAppendLabel`, `demotionProcessesLabel`, `demotionReasonLabel`, `heapFormulaLabel`, `dispatchLockLabel`.
- `@FXML HBox ringSlots` with labels `ringHeadLabel`, `ringTailLabel`, `ringCapacityLabel`.
- `@FXML VBox heapEntries`.
- `@FXML TableView<PcbRow> pcbTable` with columns `pcbPidCol`, `pcbStateCol`, `pcbPcCol`, `pcbSpCol`, `pcbPriorityCol`, `pcbWaitCol`.
- `@FXML TableView<DemotionMatrixRow> demotionTable` with columns `matrixTickCol`, `matrixRunningCol`, `matrixTier1Col`, `matrixTier2Col`, `matrixDemotedCol`, `matrixAgingCol`, `matrixDecisionCol`.
- No named constants; style class literals include `"ring-slot"`, `"ring-slot-filled"`, `"ring-slot-badge"`, `"ring-slot-pid"`, `"ring-slot-address"`, `"heap-card"`, `"heap-card-root"`, `"heap-role"`, `"heap-pid"`, `"heap-effective"`, `"heap-meta"`, `"matrix-current"`, and dynamic `"text-" + colorKey`.

## API and hooks

- `public QueueArchitectureController()` — uses the `SimulationState` singleton.
- `public QueueArchitectureController(SimulationState state)` — injects a state instance.
- `public void setOnBack(Runnable callback)` — sets the back-navigation callback.
- `@FXML private void initialize()` — registers listeners, binds labels, configures tables, and performs initial renders.
- `@FXML private void goBack()` — invokes `onBack.run()`.
- `@Override public void dispose()` — removes the state change listener.
- Private helpers: `configurePcbTable`, `configureMatrixTable`, `highlightCurrentTick`, `onSimulationChanged`, `renderRing`, `renderHeap`.

## How it works

`initialize` registers `changeListener` with the state and binds sixteen labels directly to state text properties: algorithm/clock/execution lock/ring saturation/slice register/aging decay, ring head/tail/capacity, watchdog/next pop/next append, demotion processes/reason, heap formula, and dispatch lock. It configures both tables, assigns `state.getDemotionRows()` as the matrix items, and registers a list listener on `state.getRingSlots()` that calls `renderRing()`, a list listener on `state.getHeapEntries()` that calls `renderHeap()`, and a `tickProperty` listener that calls `highlightCurrentTick()`. It then performs one initial render of each.

`configurePcbTable` maps columns with `PropertyValueFactory` to `pid`, `state`, `programCounter`, `stackPointer`, `effectivePriority`, and `waitTicks`, with items from `state.getPcbRows()`. `configureMatrixTable` maps tick, running, tier1Queue, tier2Queue, demoted, aging, and decision columns, and installs a row factory that adds `"matrix-current"` when the row's tick equals `state.getTick()` and removes it otherwise. `highlightCurrentTick()` simply refreshes the demotion table so the row factory re-evaluates.

`onSimulationChanged` switches on `SimulationChange`: `CONFIG` re-renders the ring and heap and refreshes/highlights the matrix; `TICK` only refreshes the matrix highlight; `RESET` re-renders the ring and heap and re-highlights.

`renderRing` clears the `ringSlots` HBox and creates one `VBox` per `QueueEntry`. A slot gets `"ring-slot"` and, when its PID is not `"Ø"`, `"ring-slot-filled"`. Its badge label is `"Head"` for the Head entry, `"Tail"` for a Ready entry whose index equals `state.getProcesses().size() - 1`, and `"-"` otherwise. The PID label carries `"ring-slot-pid"` plus `"text-" + colorKey.toLowerCase()`, and an address label shows `[index]`. `renderHeap` clears `heapEntries` and builds one card per `HeapEntry`: a `VBox` with `"heap-card"` and `"heap-card-root"` when the role contains `Root`; a header HBox aligned `CENTER_LEFT` with role, effective priority (`"Eff Prio: <n>.0"`), and a PID label (`"Process <pid>"`) tinted by color key; then a footer with `"Wait: <n> Ticks"` and `"Base: <n>.0"`. `goBack` delegates to `onBack`, which `MainController` wires to the cockpit. `dispose` removes the change listener.

## Inputs and outputs

- Inputs: `SimulationState` text properties, ring slots, heap entries, PCB rows, demotion rows, current tick, and process count; back-button clicks.
- Outputs: dynamically built ring/heap node trees, table contents and current-tick highlighting, bound label text, and a back-navigation callback.

## Events, state, and threading

All listeners are JavaFX property/list listeners registered in `initialize` and driven on the JavaFX Application Thread. The state change listener distinguishes CONFIG/TICK/RESET to avoid unnecessary ring and heap rebuilds on every tick. `dispose()` removes that listener when the page is left; the node-bound listeners are discarded with the FXML tree. No threads or animations are created.

## Invariants and edge cases

- `renderRing` and `renderHeap` return early if their injected containers are null.
- The "Tail" badge is inferred from the last process index, so an empty process list yields index `-1` and no Tail badge.
- `"matrix-current"` is removed before re-evaluation so stale highlighting does not accumulate.
- Tick changes only refresh the matrix, not the ring or heap.
- `onBack` is a no-op until `MainController` sets it.

## Related files

- `src/main/java/com/duckos/controllers/MainController.java` — loads this page and supplies the back callback.
- `src/main/java/com/duckos/model/state/SimulationState.java` — source of all bound properties and lists.
- `src/main/resources/com/duckos/views/queues/QueueArchitecture.fxml` — defines injected nodes and handler names.

## Verification

- `FxmlCheck`, `StateCheck`.
