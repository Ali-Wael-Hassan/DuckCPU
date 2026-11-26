# MainLayout.fxml

> Top-level JavaFX shell that hosts the application header, navigation, sidebar, and the swappable page area.

## Location

`src/main/resources/com/duckos/views/MainLayout.fxml`

## Dependencies

- `com.duckos.controllers.MainController` — declared as `fx:controller` and supplies all action handlers.
- JavaFX controls and layouts: `Button`, `Label`, `BorderPane`, `HBox`, `Region`, `StackPane`, `VBox`.
- `com.duckos.App` — loads this FXML as the primary scene root.
- `com.duckos.css.theme-template.css` — provides every `styleClass` used here after palette substitution.
- Sibling views (`SimulationCockpit.fxml`, `QueueArchitecture.fxml`, `TestCaseConfig.fxml`) — loaded into `contentArea` by the controller.

## Structure

The root is a `BorderPane` with `styleClass="app-root"`. It has three populated regions:

- `top` — a `VBox styleClass="shell-top"` containing an `HBox styleClass="header"` and an `HBox styleClass="navigation"`.
- `left` — a `VBox styleClass="sidebar"` containing the subsystem buttons, a growing `Region`, and an `HBox`/`VBox styleClass="engine-footer"` block.
- `center` — an empty `StackPane fx:id="contentArea" styleClass="content-area"` used as the page host.
- `bottom` and `right` are not defined.

## Contents and behavior

Imports are explicit: `javafx.scene.control.Button`, `javafx.scene.control.Label`, `javafx.scene.layout.BorderPane`, `javafx.scene.layout.HBox`, `javafx.scene.layout.Region`, `javafx.scene.layout.StackPane`, and `javafx.scene.layout.VBox`. The XML root declares the `fx` namespace at `https://javafx.com/fxml` and sets `fx:controller="com.duckos.controllers.MainController"`.

The header `HBox` holds the brand tokens (`DUCKOS`, `//`, `SIM`), a growing `Region`, the clock caption and `shellClock` value, the algorithm caption and `shellAlgo` value, the `themeBtn` toggle, and an avatar glyph. Source comments mark `top is the bar on top`, `load main page`, `load queue page`, `load config page`, `Another way to access the pages`, and `Page Content`.

`fx:id` values and navigation hooks:

- `shellClock` — clock readout, initial text `0011 ns`.
- `shellAlgo` — algorithm chip, initial text `ACS Adaptive (Q=3τ)`.
- `themeBtn` — button text `◐  Theme: System`, `onAction="#toggleTheme"`.
- `navSimulation`, `navQueues`, `navTests` — top navigation buttons wired to `#showSimulation`, `#showQueues`, `#showTestCases`.
- `sideCore`, `sideQueues`, `sideProfiles` — sidebar buttons wired to the same three handlers respectively.
- `contentArea` — the `StackPane` into which the controller loads the selected page.

The sidebar also contains a `SUBSYSTEMS` section label and an engine footer with `DUCK ENGINE`, a status dot, and `dummy-duck-sim`. Growing `Region` nodes push the footer to the bottom and push the header items apart. The duplicated top and sidebar navigation gives two entry points to the same three controller actions. Important layout classes are `app-root`, `shell-top`, `header`, `brand-token`, `brand-slash`, `brand-token-strong`, `muted`, `clock`, `chip-text`, `ghost-button`, `avatar`, `navigation`, `sidebar`, `section-label`, `engine-footer`, `engine-dot`, `engine-version`, and `content-area`.

## Inputs and outputs

- Inputs: user clicks on the six navigation/theme buttons; controller-driven text and style updates for clock, algorithm, theme label, and active navigation state.
- Outputs: the selected view is placed into `contentArea`; the theme toggle calls `MainController.toggleTheme`; shell status labels reflect simulation state.

## Integration points

- `src/main/java/com/duckos/App.java` — loads this file as the primary FXML root.
- `src/main/java/com/duckos/controllers/MainController.java` — implements `toggleTheme`, `showSimulation`, `showQueues`, and `showTestCases`.
- `src/main/resources/com/duckos/css/theme-template.css` — defines the shell, navigation, sidebar, and content-area style families.
- `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` — default cockpit page target.
- `src/main/resources/com/duckos/views/queues/QueueArchitecture.fxml` — queue page target.
- `src/main/resources/com/duckos/views/config/TestCaseConfig.fxml` — configuration page target.

## Invariants and edge cases

- `contentArea` is intentionally empty in FXML; it must be populated by the controller before the user sees page content.
- The top and sidebar buttons duplicate handler targets, so both routes must stay in sync with the controller's page registry.
- `themeBtn` label text mirrors the current theme mode; its `System` default is a display string, not a JSON palette key.
- All runtime colors come from CSS classes; no inline color is set in this FXML.

## Related files

- `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` — one of the pages hosted in the center pane.
- `src/main/resources/com/duckos/views/queues/QueueArchitecture.fxml` — one of the pages hosted in the center pane.
- `src/main/resources/com/duckos/views/config/TestCaseConfig.fxml` — one of the pages hosted in the center pane.
- `src/main/resources/com/duckos/css/themes.json` — palette source used by the theme toggle.

## Verification

- `FxmlCheck`
- Maven build
