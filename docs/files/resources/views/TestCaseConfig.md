# TestCaseConfig.fxml

> Configuration screen for selecting presets, editing global scheduling parameters, and editing the process workload matrix.

## Location

`src/main/resources/com/duckos/views/config/TestCaseConfig.fxml`

## Dependencies

- `com.duckos.controllers.config.TestCaseConfigController` — declared `fx:controller`, provides `onAction`/`onMouseClicked` handlers and builds the editable table.
- JavaFX imports: `Button`, `Label`, `ScrollPane`, `TableColumn`, `TableView`, `TextField`, `HBox`, `Region`, `VBox`.
- `com.duckos.css.theme-template.css` — preset cards, parameter inputs, table, and action button styles.
- `com.duckos.enums.Preset`, `com.duckos.data.SimulationConfig` — conceptual data sources behind the preset cards and parameter fields.

## Structure

Root is a `ScrollPane fitToWidth="true" styleClass="page-scroll"` whose content is a `VBox spacing="20" styleClass="page"`. The page has three blocks:

1. Header `VBox spacing="10"` with a hidden back button, the title/subtitle `HBox`, and three action buttons.
2. Presets and parameters `VBox spacing="14"`: a section heading `HBox`, a row of three `preset-card` `VBox` nodes, and a row of three `parameter-card` `VBox` nodes.
3. Process table `VBox spacing="10"`: a heading with an `Add Process` button, an editable `TableView`, and an informational hint `HBox`.

## Contents and behavior

Imports are `javafx.scene.control.Button`, `javafx.scene.control.Label`, `javafx.scene.control.ScrollPane`, `javafx.scene.control.TableColumn`, `javafx.scene.control.TableView`, `javafx.scene.control.TextField`, `javafx.scene.layout.HBox`, `javafx.scene.layout.Region`, and `javafx.scene.layout.VBox`. The root declares `xmlns:fx="https://javafx.com/fxml"` and `fx:controller="com.duckos.controllers.config.TestCaseConfigController"`. Comments mark the header, presets and parameters, and process table sections.

`fx:id` values and handlers:

- Header actions: `resetDefaultsBtn` (`#resetDefaults`), `randomizeBtn` (`#randomize`), `applyLaunchBtn` (`#applyLaunch`, `styleClass="primary-button"`).
- Preset cards: `presetBaselineBtn`, `presetActiveBtn`, `presetCustomBtn`, each a `VBox` with `onMouseClicked` bound to `#selectBaseline`, `#selectActive`, `#selectCustom` respectively. Each card has its own hidden `ACTIVE` status chip; the controller reveals one.
- Parameter fields: `inputQuantum` (default `3`), `inputContextSwitch` (default `1`), `inputAging` (default `4`), plus `agingFormulaPreview` showing the derived `⌊Wait / 4⌋ Boost` text.
- Process table: `processTable` (`editable="true"`, `prefHeight="280"`, `styleClass="data-table"`) with columns `pidCol`, `queueCol`, `typeCol`, `arrivalCol`, `burstCol`, `priorityCol`, `actionsCol`. The `typeCol` line carries the source comment `type drives process color`.

The header back button is present but `visible="false" managed="false"` and has no `fx:id` or action; the active screen is reached through the cockpit. The table uses `CONSTRAINED_RESIZE_POLICY`. The `Add Process` button uses `#addProcess`. Initial parameter text defines the baseline/active defaults (Q=3τ, CS=1τ, k=4). Important style classes include `page-scroll`, `page`, `headline-xl`, `body-small`, `muted`, `ghost-button`, `primary-button`, `label-caps`, `accent`, `preset-card`, `preset-idle`, `surface`, `panel`, `parameter-card`, `input-frame`, `parameter-input`, `status-chip`, `success-chip`, `data-table`, and `link-button`.

## Inputs and outputs

- Inputs: preset card clicks, parameter text field edits, randomize/reset actions, and inline edits or row actions in the process table.
- Outputs: an updated `SimulationConfig`/workload applied to and launched in the simulation, with the timeline, Gantt, and telemetry recalculated; the on-screen preview text and active preset highlight reflect the current selection.

## Integration points

- `src/main/java/com/duckos/controllers/config/TestCaseConfigController.java` — implements all handlers and table cell factories.
- `src/main/java/com/duckos/enums/Preset.java` — model for baseline/active/custom preset selection.
- `src/main/java/com/duckos/data/SimulationConfig.java` — target of the parameter and table edits.
- `src/main/java/com/duckos/controllers/MainController.java` — navigates to this page via `#showTestCases`.
- `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` — source page and launch destination for `#applyLaunch`.

## Invariants and edge cases

- Parameter fields are free-form `TextField`s; validation is the controller's responsibility (invalid numeric input must not reach the solver).
- Only one preset `ACTIVE` chip should be visible, and its visibility is controller-managed; all chips are hidden in FXML.
- Column `fx:id`s are required because the controller wires cell factories/actions onto them, especially `actionsCol` for row deletion.
- The hidden back button is intentionally inert; do not rely on it for navigation from this screen.
- Per the on-page note, any change resets the current timeline and recalculates Gantt and telemetry metrics.

## Related files

- `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` — page that opens this config through `editParameters`.
- `src/main/resources/com/duckos/views/MainLayout.fxml` — shell navigation entry `navTests`/`sideProfiles`.
- `src/main/resources/com/duckos/css/theme-template.css` — preset and table styling.

## Verification

- `FxmlCheck`
- Maven build
