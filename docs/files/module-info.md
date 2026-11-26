# module-info

> Java module descriptor declaring the application module, its dependencies, the controller packages opened to FXML, and the packages exported to other modules.

## Location

`src/main/java/module-info.java`

## Dependencies

- `javafx.controls` — required transitively, so modules reading `com.duckos` also read JavaFX controls.
- `javafx.fxml` — required for `FXMLLoader` and FXML reflection.
- `com.fasterxml.jackson.databind` — required for `ObjectMapper` and JSON tree parsing used by the theme system.
- `com.duckos.controllers`, `com.duckos.controllers.cockpit`, `com.duckos.controllers.config`, `com.duckos.controllers.queues` — opened to `javafx.fxml` so `FXMLLoader` can instantiate controller classes and inject `@FXML` members.
- `com.duckos`, `com.duckos.model`, `com.duckos.model.scheduler`, `com.duckos.model.state`, `com.duckos.theme`, `com.duckos.theme.palette` — exported for use by other modules (the application entry point, model/simulation API, and public theme API).

## Fields and constants

- None. The file is a module declaration and declares no fields or constants.

## API and hooks

- `module com.duckos { ... }` — the module declaration itself.
- `requires transitive javafx.controls` — dependency propagation to consumers of the module.
- `requires javafx.fxml` and `requires com.fasterxml.jackson.databind` — non-transitive dependencies used internally.
- `opens ... to javafx.fxml` (four controller packages) — reflective access for FXML loading and controller injection.
- `exports ...` (six packages) — compile-time and runtime access for consumers.

## How it works

The descriptor defines the module boundary used both at compile time and at runtime. `javafx.controls` is declared `requires transitive` because the public API in the exported packages exposes JavaFX control and scene types; any module that reads `com.duckos` therefore automatically reads the controls module. `javafx.fxml` and Jackson databind are plain `requires` dependencies: they are implementation details of FXML loading and theme JSON parsing, and are not re-exported.

The four `opens ... to javafx.fxml` directives are what make the FXML files usable. `FXMLLoader` needs reflective access to controller classes, their no-argument constructors (as a fallback), and their private `@FXML` fields and handler methods. Controller packages are deliberately not exported; they are only opened to `javafx.fxml`, so cross-module Java code cannot compile against controller internals while the loader can still wire them up.

The six `exports` directives publish the application entry point (`com.duckos`), the simulation model and state packages, and the theme API. Note that `com.duckos.theme.palette` is exported even though most of its helper classes are package-private; `SystemPalette` is the public facade in that package. The module declares no `provides`/`uses` services and no automatic main-class declaration; launching is handled by `App.main`.

## Inputs and outputs

- Inputs: none at runtime; the descriptor is consumed by the Java compiler and module system.
- Outputs: a compiled `module-info.class` defining the `com.duckos` module graph, reflection permissions, and exported API.

## Events, state, and threading

The descriptor has no runtime behavior of its own. Its `opens` directives enable the reflection performed by `FXMLLoader` during scene construction on the JavaFX Application Thread. There is no state, listener, or thread created by this file.

## Invariants and edge cases

- Every package containing an FXML controller must be opened to `javafx.fxml`; adding a controller in a new package without an `opens` directive would break FXML loading at runtime.
- Missing any of the three required modules prevents compilation or module resolution.
- Because controller packages are opened rather than exported, only reflection, not normal compiled access, can reach them from other modules.
- `requires transitive javafx.controls` cannot be dropped without forcing downstream modules to declare their own JavaFX controls dependency.

## Related files

- `src/main/java/com/duckos/App.java` — entry point in the exported `com.duckos` package.
- `src/main/java/com/duckos/controllers/MainController.java` — lives in a package opened to `javafx.fxml`.
- `src/main/java/com/duckos/theme/ThemeManager.java` — exported API that uses the required Jackson databind module.
- `src/main/resources/com/duckos/views/MainLayout.fxml` — loaded using the reflection access granted here.

## Verification

- None.
