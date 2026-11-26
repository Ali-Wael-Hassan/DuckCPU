# MainController

> Root FXML controller that hosts page navigation, binds shell labels, and disposes page controllers when switching views.

## Location

`src/main/java/com/duckos/controllers/MainController.java`

## Dependencies

- `java.io.IOException` — FXML load failure handling.
- `com.duckos.controllers.cockpit.SimulationCockpitController` — simulation/cockpit page controller.
- `com.duckos.controllers.config.TestCaseConfigController` — test-case configuration page controller.
- `com.duckos.controllers.queues.QueueArchitectureController` — queue architecture page controller.
- `com.duckos.model.state.SimulationState` — shared simulation state.
- `com.duckos.theme.ThemeManager` — theme label binding and mode cycling.
- `javafx.fxml.FXML`, `javafx.fxml.FXMLLoader` — FXML injection and loading.
- `javafx.scene.Parent`, `javafx.scene.control.Button`, `javafx.scene.control.Label`, `javafx.scene.layout.StackPane` — injected UI nodes.

## Fields and constants

- `state` — final `SimulationState` supplied by the constructor and shared with every page controller.
- `currentPage` — the active `SimulationViewController`, or null; used to call `dispose()` before navigation.
- `@FXML StackPane contentArea` — container whose children are replaced with the loaded page.
- `@FXML Button navSimulation`, `navQueues`, `navTests` — top navigation buttons.
- `@FXML Button sideCore`, `sideQueues`, `sideProfiles` — side navigation buttons.
- `@FXML Button themeBtn` — button whose text is bound to the theme label.
- `@FXML Label shellClock`, `shellAlgo` — shell status labels bound to state text properties.
- No named constants; page resource names are string literals (`"MainLayout.fxml"`, `"cockpit/SimulationCockpit.fxml"`, `"queues/QueueArchitecture.fxml"`, `"config/TestCaseConfig.fxml"`) and the active style class is the literal `"active-nav"`.

## API and hooks

- `public MainController()` — uses `SimulationState.getInstance()`.
- `public MainController(SimulationState state)` — injects a specific state instance.
- `public static FXMLLoader createLoader(String page, Object controller)` — builds a loader whose controller factory reuses the supplied controller or reflectively creates a no-arg instance.
- `@FXML private void initialize()` — binds status labels and shows the simulation page.
- `@FXML private void showQueues()`, `showSimulation()`, `showTestCases()` — navigation handlers.
- `@FXML private void toggleTheme()` — calls `ThemeManager.getInstance().cycle()`.
- Private helpers: `loadPage(String, Object, Button...)`, `markActive(Button...)`, `openTestCases()`, `openQueues()`, `showSimulationPage()`.

## How it works

`createLoader` constructs an `FXMLLoader` from `/com/duckos/views/ + page` and installs a controller factory. If the requested controller type matches the supplied instance (`type.isInstance(controller)`), that instance is returned; otherwise the factory calls the type's no-argument constructor reflectively and wraps `ReflectiveOperationException` in `IllegalStateException`. This lets `App` and `MainController` construct controllers with a chosen `SimulationState` while FXML can still instantiate simple controllers.

`initialize` binds `shellClock.textProperty()` to `state.shellClockTextProperty()`, `shellAlgo.textProperty()` to `state.algorithmTextProperty()`, and `themeBtn.textProperty()` to `ThemeManager.getInstance().labelProperty()`. It then calls `showSimulationPage()`, so the cockpit is the initial page.

Page navigation goes through `loadPage`. If `currentPage` is non-null, its `dispose()` method is called and the reference is cleared first, detaching the old controller's listeners. The loader for the requested FXML is created and loaded; if the controller implements `SimulationViewController`, it becomes `currentPage`. The loaded root replaces `contentArea`'s children via `setAll(root)`, and `markActive` removes `"active-nav"` from all six navigation buttons and adds it to the supplied ones. An `IOException` is rethrown as `IllegalStateException`.

The three page openers wire cross-page callbacks. `showSimulationPage()` creates a `SimulationCockpitController`, loads the cockpit FXML with `navSimulation` and `sideCore` active, then sets its `onShowConfig` callback to `openTestCases` and `onShowQueues` callback to `openQueues`. `openTestCases()` creates a `TestCaseConfigController`, loads the config FXML with `navTests` and `sideProfiles` active, and sets `setOnApply(this::showSimulationPage)` so the config page's Apply/Launch action returns to the cockpit. `openQueues()` creates a `QueueArchitectureController`, loads the queues FXML with `navQueues` and `sideQueues` active, and sets `setOnBack(this::showSimulationPage)` to return from the queue view. The FXML handler methods simply delegate to these openers, and `toggleTheme()` cycles the theme manager.

## Inputs and outputs

- Inputs: user clicks on navigation, theme, and page buttons; an optional injected `SimulationState`; FXML resources under `/com/duckos/views/`.
- Outputs: one active page in `contentArea`, updated active-navigation styling, bound shell/theme labels, and disposal of the previous page controller.

## Events, state, and threading

All work happens on the JavaFX Application Thread in response to FXML initialization or button actions. Label bindings observe state and theme properties, so text updates automatically when those properties change. Each `SimulationViewController` is disposed on navigation away from its page; page controllers in turn remove their own state listeners. There is no background work or explicit disposal for `MainController` itself.

## Invariants and edge cases

- Only one page is displayed at a time, and the previous page is disposed before a new one is loaded.
- A controller passed to `createLoader` is reused; otherwise a public no-arg constructor is required.
- Navigation buttons not supplied to `loadPage` lose the `active-nav` class.
- Callbacks default to no-ops in the page controllers, so navigation still works if a callback is not set.
- `markActive` tolerates null button arguments.
- FXML load errors are converted to `IllegalStateException` with the page name.

## Related files

- `src/main/java/com/duckos/App.java` — uses `createLoader` for the root layout.
- `src/main/java/com/duckos/controllers/SimulationViewController.java` — lifecycle interface used during navigation.
- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — initial page and source of config/queues callbacks.
- `src/main/java/com/duckos/controllers/config/TestCaseConfigController.java` — config page whose apply callback returns here.
- `src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java` — queues page whose back callback returns here.
- `src/main/resources/com/duckos/views/MainLayout.fxml` — layout defining the injected nodes and handler names.

## Verification

- `FxmlCheck`.
