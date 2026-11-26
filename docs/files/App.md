# App

> JavaFX application entry point that constructs the main scene, attaches the theme manager, and displays the primary stage.

## Location

`src/main/java/com/duckos/App.java`

## Dependencies

- `java.io.IOException` — declared by the `start` override.
- `com.duckos.controllers.MainController` — supplies the loader factory and the root controller.
- `com.duckos.model.state.SimulationState` — singleton simulation state passed to the controller.
- `com.duckos.theme.ThemeManager` — singleton theme service attached to the scene.
- `javafx.application.Application` — base class and `launch` entry point.
- `javafx.fxml.FXMLLoader` — loads the FXML layout.
- `javafx.scene.Parent`, `javafx.scene.Scene`, `javafx.stage.Stage` — scene graph and window types.

## Fields and constants

- No fields are declared in `App`.
- The values `1440` and `900` are literals used for the initial scene size, not named constants.
- The window title is the literal `"DuckOS // Themed SIM"`.
- The FXML resource name is the literal `"MainLayout.fxml"`, passed to `MainController.createLoader`.

## API and hooks

- `public void start(Stage stage) throws IOException` — JavaFX lifecycle hook; builds and shows the UI.
- `public static void main(String[] args)` — calls `launch(args)` to start the JavaFX runtime.
- No `@FXML` fields or handlers; `App` is not an FXML controller.

## How it works

`start` first obtains the shared `SimulationState` via `SimulationState.getInstance()`. It then creates an `FXMLLoader` through `MainController.createLoader("MainLayout.fxml", new MainController(state))`. That factory installs a controller factory on the loader so the already-constructed `MainController` (carrying the chosen state instance) is used instead of a reflectively created default one. Calling `loader.load()` parses `MainLayout.fxml`, injects its `@FXML` fields and handlers, and invokes the controller's `initialize()` method.

The loaded `Parent` becomes the root of a `Scene` sized 1440 × 900. Before the window is shown, `ThemeManager.getInstance().attachScene(scene)` is called. That call applies cached theme data immediately by generating a stylesheet and setting it on the scene, then starts the system watcher and schedules background refresh. Doing this before `stage.show()` means the first rendered frame is styled without blocking on desktop detection; a detected system palette is published shortly afterward when refresh completes.

Finally the stage title is set, the scene is assigned, and `stage.show()` makes the window visible. `main` does nothing beyond delegating to JavaFX's `launch(args)`, which creates the `Stage` and calls `start` on the JavaFX Application Thread.

## Inputs and outputs

- Inputs: the JavaFX-provided `Stage`, command-line `args`, the `SimulationState` singleton, and the `MainLayout.fxml` resource.
- Outputs: a visible 1440 × 900 window titled `DuckOS // Themed SIM`, containing the loaded FXML tree with a theme stylesheet attached to its scene.

## Events, state, and threading

`start` executes on the JavaFX Application Thread. The FXML load triggers the controller's `initialize()`, which binds shell labels and navigates to the cockpit page. `attachScene` registers the theme manager with the scene, starts its daemon watcher and refresh executor, and schedules detection off-thread; subsequent theme changes are applied through JavaFX properties and coalesced `Platform.runLater` calls. `App` defines no listeners or disposer of its own, and performs no background work. An `IOException` from `loader.load()` propagates out of `start`.

## Invariants and edge cases

- The `SimulationState` singleton must be available before the loader is created, because it is injected into `MainController`.
- `MainLayout.fxml` must resolve on the classpath; otherwise `loader.load()` throws and the application fails to start.
- Theme attachment must happen before `stage.show()` so styling is present on the first frame.
- Only one `Scene` is created; `ThemeManager` is a singleton that holds a reference to it.
- No explicit shutdown hook exists; the theme watcher and refresh executor are daemon threads that end with the JVM.

## Related files

- `src/main/java/com/duckos/controllers/MainController.java` — root controller constructed and injected here.
- `src/main/java/com/duckos/model/state/SimulationState.java` — shared state singleton provided to the controller.
- `src/main/java/com/duckos/theme/ThemeManager.java` — attached to the scene before display.
- `src/main/resources/com/duckos/views/MainLayout.fxml` — FXML layout loaded at startup.

## Verification

- `FxmlCheck`.
