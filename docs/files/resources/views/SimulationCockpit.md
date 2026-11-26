# SimulationCockpit.fxml

> Primary simulation dashboard: configuration strip, playback controls, generated Gantt horizon, queue panels, metrics, telemetry, and trade-off chart.

## Location

`src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml`

## Dependencies

- `com.duckos.controllers.cockpit.SimulationCockpitController` — declared `fx:controller`, supplies every `onAction` handler and populates dynamic regions.
- `com.duckos.controllers.cockpit.CockpitRenderer` — builds the runtime Gantt blocks, time-ruler labels, legend entries, ring/heap cards, and canvas chart.
- `com.duckos.controllers.cockpit.CockpitPlayback` — drives play/pause and step state reflected by the transport controls.
- JavaFX imports: `Canvas`, `Button`, `Label`, `ScrollPane`, `Spinner`, `TableColumn`, `TableView`, `cell.PropertyValueFactory`, `HBox`, `Region`, `StackPane`, `VBox`.
- `com.duckos.css.theme-template.css` — supplies all `styleClass` styling, including the Gantt color families.
- Model rows (`TelemetryRow`, `TimelineSegment`) — bound by `PropertyValueFactory` and the renderer.

## Structure

The root is a `ScrollPane fitToWidth="true" styleClass="page-scroll"`. Its `content` is a `VBox spacing="16" styleClass="page"` with four top-level sections:

1. Configuration and workload row — `HBox spacing="12" styleClass="surface-low panel"` with algorithm segmented buttons, parameter badge/edit button, and workload preset buttons.
2. Transport strip — `VBox spacing="10" styleClass="surface panel"` with a control `HBox`, a clock pill, a speed pill, a throughput label, and the separate legend `HBox`.
3. Gantt horizon — `VBox spacing="10" styleClass="surface-low panel"` containing a heading `HBox`, the `timeRuler` `HBox`, and a `StackPane ganttContainer` that overlays `ganttBlocks` and `playhead`.
4. Two-column workspace — `HBox spacing="16" alignment="TOP_LEFT"` with a wider left column (`prefWidth="760" minWidth="520"`) for active core and queue panels, and a right column (`prefWidth="560" minWidth="420"`) for metrics, telemetry, chart, and export actions.

## Contents and behavior

All JavaFX types are explicitly imported at the top of the file: `javafx.scene.canvas.Canvas`, `javafx.scene.control.Button`, `javafx.scene.control.Label`, `javafx.scene.control.ScrollPane`, `javafx.scene.control.Spinner`, `javafx.scene.control.TableColumn`, `javafx.scene.control.TableView`, `javafx.scene.control.cell.PropertyValueFactory`, `javafx.scene.layout.HBox`, `javafx.scene.layout.Region`, `javafx.scene.layout.StackPane`, `javafx.scene.layout.VBox`. The root uses `xmlns:fx="https://javafx.com/fxml"` and `fx:controller="com.duckos.controllers.cockpit.SimulationCockpitController"`. Source comments label the configuration/workload row, algorithm selection, parameter values, test case, transport strip, control menu, play controls, frame info, speed controls, final throughput, legend, Gantt horizon, ruler, two-column workspace, active core, Tier 1, Tier 2, metrics, telemetry, trade-off curve, and navigation actions.

`fx:id` values and action hooks:

- Algorithm and parameters: `algorithmAcsBtn` (`#toggleAcs`), `algorithmSrtfBtn` (`#toggleSrtf`), `paramBadge`, `editParamsBtn` (`#editParameters`).
- Workload presets: `workloadTc1Btn` (`#selectBaseline`), `workloadTc2Btn` (`#selectActive`), `workloadCustomBtn` (`#selectCustom`).
- Transport: `btnPrev` (`#undoStep`), `btnPlay` (`#playPause`), `btnNext` (`#redoStep`), `btnReset` (`#resetSimulation`), `clockDisplay`, `clockTotal`, `speedInput`, `throughputLabel`.
- Gantt: `timeRuler`, `ganttContainer`, `ganttBlocks`, `playhead`.
- Legend: `legendItems`.
- Active core: `activeCoreStatus`, `activeCoreTitle`, `activeCoreDetail`, `csRemaining`.
- Tier 1 / Tier 2: `tier1Summary`, `tier1Items`, `demotionText`, `tier2Summary`, `tier2Items`.
- Metrics: `avgTurnaround`, `avgTurnaroundNote`, `avgWaiting`, `avgWaitingNote`, `avgResponse`, `avgResponseNote`, `csCost`, `csCostDetail`.
- Telemetry: `telemetryCount`, `telemetryTable`.
- Chart: `optimalQLabel`, `tradeoffCanvas`, `selectedQLabel`.
- Footer actions: `exportBtn` (`#exportTelemetry`), `viewInternalsBtn` (`#viewInternals`).

Gantt implementation details: the horizon is a horizontal, expanding timeline. `HBox fx:id="timeRuler" spacing="0" styleClass="time-ruler"` is an empty container that the renderer fills with per-tick labels. `StackPane fx:id="ganttContainer" styleClass="gantt-container" minHeight="48"` contains `HBox fx:id="ganttBlocks" spacing="0" alignment="CENTER_LEFT" styleClass="gantt-blocks"` plus a `Region fx:id="playhead" styleClass="playhead" prefWidth="2"`. There are no hardcoded task blocks in FXML: blocks, their widths, the 16px inter-block spacing, and the playhead position are produced at runtime by the renderer. The `HBox` legend is a separate empty `HBox fx:id="legendItems" spacing="16" alignment="CENTER_LEFT" styleClass="legend"` that follows the process list and is populated dynamically.

Playback controls use plain glyphs. `btnPlay` has no `text`; its graphic is an `HBox` containing `Label fx:id="playIcon" text="⏸" styleClass="play-icon"` and `Label fx:id="playText" text="HALT" styleClass="transport-label"`. The controller swaps glyph and transport styleClass as playback toggles. Other controls use the glyphs `⏮`, `⏭`, and `↺`. Initial styleClass is `transport-idle`, with `icon-button` on the step/reset buttons and `danger-hover` on reset.

Telemetry shows process type explicitly. `TableView fx:id="telemetryTable"` uses `CONSTRAINED_RESIZE_POLICY` and eight columns: `PID` (`property="pid"`), `Type` (`property="type"`, `prefWidth="90"`, marked by the comment `telemetry shows process type`), `Arr`, `Burst`, `Finish`, `Wait`, `TAT`, and `Resp` bound to the corresponding row properties via `PropertyValueFactory`.

Important layout classes include `page-scroll`, `page`, `surface`, `surface-low`, `panel`, `segmented`, `mono-small`, `muted`, `label-caps`, `ghost-button`, `icon-button`, `transport-idle`, `danger-hover`, `play-icon`, `transport-label`, `clock-pill`, `clock-display`, `speed-input`, `legend`, `time-ruler`, `gantt-container`, `gantt-blocks`, `playhead`, `core-icon`, `status-chip`, `error-chip`, `headline`, `code-large`, `dot-primary`, `dot-tertiary`, `chip`, `policy-banner`, `metric-card`, `metric-value`, `data-table`, `chart-frame`, `wide-button`, and `accent-button`.

## Inputs and outputs

- Inputs: algorithm/workload button clicks, parameter edit action, transport and speed controls, export/view actions, plus controller/renderer updates to every `fx:id`.
- Outputs: a generated Gantt timeline with ruler, legend, and playhead; live queue, metric, telemetry, and trade-off chart displays; exported telemetry and navigation to queue internals.

## Integration points

- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — binds all listed `fx:id` values and handlers.
- `src/main/java/com/duckos/controllers/cockpit/CockpitRenderer.java` — fills `timeRuler`, `ganttBlocks`, `legendItems`, queue containers, and `tradeoffCanvas`.
- `src/main/java/com/duckos/controllers/cockpit/CockpitPlayback.java` — drives play/pause state shown by `playIcon` and `playText`.
- `src/main/java/com/duckos/data/TelemetryRow.java` — backing properties for the telemetry table.
- `src/main/resources/com/duckos/css/theme-template.css` — Gantt, transport, legend, and table styling.
- `src/main/java/com/duckos/controllers/MainController.java` — host that swaps this view into the shell.

## Invariants and edge cases

- `timeRuler`, `ganttBlocks`, and `legendItems` must remain empty in FXML; runtime population is mandatory for the Gantt to render.
- The Gantt is horizontal and expands with the generated timeline; spacing and block sizing belong to the renderer, not to FXML or CSS padding.
- Telemetry column properties must match `TelemetryRow` getters, including `type`, or cells render blank.
- `btnPlay` has no static text; its visible state depends entirely on `playIcon` and `playText` being updated by the controller.
- `speedInput` is an editable `Spinner`, so the controller must handle user-entered values and focus loss.
- With `fitToWidth="true"`, the page scrolls vertically; the chart `Canvas` has fixed `width="480" height="110"`.

## Related files

- `src/main/resources/com/duckos/views/MainLayout.fxml` — shell that loads this cockpit page.
- `src/main/resources/com/duckos/views/queues/QueueArchitecture.fxml` — destination of `#viewInternals`.
- `src/main/resources/com/duckos/views/config/TestCaseConfig.fxml` — destination of `#editParameters`.
- `src/main/resources/com/duckos/css/themes.json` — source of the Gantt palette tokens.

## Verification

- `FxmlCheck`
- Maven build
