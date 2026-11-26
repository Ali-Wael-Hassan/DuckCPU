# QueueArchitecture.fxml

> Diagnostic view exposing the scheduler's ring buffer, demotion pipeline, min-heap, heuristic matrix, and PCB registers.

## Location

`src/main/resources/com/duckos/views/queues/QueueArchitecture.fxml`

## Dependencies

- `com.duckos.controllers.queues.QueueArchitectureController` — declared `fx:controller`, supplies `#goBack` and populates all dynamic containers and tables.
- JavaFX imports: `Button`, `Label`, `ScrollPane`, `TableColumn`, `TableView`, `cell.PropertyValueFactory`, `HBox`, `Region`, `VBox`.
- `com.duckos.css.theme-template.css` — ring slot, heap card, mode strip, formula, data-table, and status-chip styles.
- Model rows (`DemotionMatrixRow`, `PcbRow`) — back the two `TableView`s via `PropertyValueFactory`.
- `com.duckos.controllers.MainController` — host that navigates to this page.

## Structure

Root is a `ScrollPane fitToWidth="true" styleClass="page-scroll"` whose content is a `VBox spacing="18" styleClass="page"`. Sections:

1. Header `VBox spacing="8" styleClass="surface-low panel"` with back button, title, cycle label, and a `mode-strip` `HBox`.
2. Status ribbon `HBox spacing="12"` with four equal `surface panel tile` cards.
3. Two-column `HBox spacing="16" alignment="TOP_LEFT"` grid, each column `prefWidth="680" minWidth="480"`:
   - Left: Tier 1 FIFO ring panel, demotion pipeline panel, heuristic demotion matrix table.
   - Right: Tier 2 min-heap panel and active CPU socket/PCB table.

## Contents and behavior

Imports are `javafx.scene.control.Button`, `javafx.scene.control.Label`, `javafx.scene.control.ScrollPane`, `javafx.scene.control.TableColumn`, `javafx.scene.control.TableView`, `javafx.scene.control.cell.PropertyValueFactory`, `javafx.scene.layout.HBox`, `javafx.scene.layout.Region`, and `javafx.scene.layout.VBox`. The root declares `xmlns:fx="https://javafx.com/fxml"` and `fx:controller="com.duckos.controllers.queues.QueueArchitectureController"`. Comments mark the header, status ribbon, two-column architecture grid, Tier 1 ring, demotion pipeline, per-tick demotion matrix, Tier 2 heap, and PCB table.

`fx:id` values and handlers:

- Header: `backBtn` (`#goBack`, `styleClass="link-button"`), `cycleLabel`, `algorithmModeLabel`.
- Status tiles: `activeLockLabel`, `t1SaturationLabel`, `sliceRegisterLabel`, `agingDecayLabel`.
- Tier 1 ring: `ringCapacityLabel`, `ringSlots` (empty `HBox` filled at runtime), `nextPopLabel`, `nextAppendLabel`, `ringHeadLabel`, `ringTailLabel`, `watchdogLabel`.
- Demotion pipeline: `demotionProcessesLabel`, `demotionReasonLabel`.
- Demotion matrix table: `demotionTable` with columns `matrixTickCol`, `matrixRunningCol`, `matrixTier1Col`, `matrixTier2Col`, `matrixDemotedCol`, `matrixAgingCol`, `matrixDecisionCol`, bound to properties `tick`, `running`, `tier1Queue`, `tier2Queue`, `demoted`, `aging`, `decision`.
- Tier 2 heap: `heapEntries` (empty `VBox` filled at runtime), `heapFormulaLabel`, `dispatchLockLabel`.
- PCB table: `pcbTable` with columns `pcbPidCol`, `pcbStateCol`, `pcbPcCol`, `pcbSpCol`, `pcbPriorityCol`, `pcbWaitCol`, bound to properties `pid`, `state`, `programCounter`, `stackPointer`, `effectivePriority`, `waitTicks`.

Both tables use `CONSTRAINED_RESIZE_POLICY`. `ringSlots` and `heapEntries` are empty in FXML; the controller creates ring slot and heap card nodes from live simulation state. Important style classes include `page-scroll`, `page`, `surface-low`, `surface`, `panel`, `mode-strip`, `engine-dot`, `label-caps`, `tile`, `code-large`, `inner-frame`, `meta-tile`, `dot-primary`, `dot-secondary`, `dot-tertiary`, `status-chip`, `tertiary-chip`, `success-chip`, `formula`, `dispatch-icon`, `data-table`, `mono-small`, `strong`, `accent`, `secondary`, `tertiary`, `error`, and `link-button`.

## Inputs and outputs

- Inputs: the back-button click; controller-driven updates from the current simulation snapshot (cycle, algorithm mode, ring indices, heap contents, matrix rows, PCB state).
- Outputs: a live architectural readout of queue internals and a navigation hook back to the simulation cockpit.

## Integration points

- `src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java` — populates all `fx:id` nodes and implements `#goBack`.
- `src/main/java/com/duckos/data/DemotionMatrixRow.java` — row model for `demotionTable`.
- `src/main/java/com/duckos/data/PcbRow.java` — row model for `pcbTable`.
- `src/main/java/com/duckos/model/state/SimulationState.java` — source of the snapshot rendered here.
- `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` — origin of the `#viewInternals` navigation and target of `#goBack`.
- `src/main/resources/com/duckos/css/theme-template.css` — visual styles for ring, heap, matrix, and PCB sections.

## Invariants and edge cases

- `ringSlots` and `heapEntries` must remain empty in FXML; they are renderer-managed dynamic regions.
- `PropertyValueFactory` property names must match the getters on `DemotionMatrixRow` and `PcbRow`, or columns render empty.
- Static labels such as `8 Slots / 64B` and `Tier 2 Binary Min-Heap` are explanatory text; live values are shown in the `fx:id` labels.
- The back button is the only navigation hook; the page is otherwise read-only.

## Related files

- `src/main/resources/com/duckos/views/MainLayout.fxml` — shell navigation entry `navQueues`/`sideQueues`.
- `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` — cockpit page from which internals are viewed.
- `src/main/resources/com/duckos/css/themes.json` — palette tokens used by the queue/heap styles.

## Verification

- `FxmlCheck`
- Maven build
