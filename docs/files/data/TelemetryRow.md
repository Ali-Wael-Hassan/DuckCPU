# TelemetryRow

> JavaFX-backed row model for per-process effectiveness metrics in the cockpit telemetry table.

## Location

`src/main/java/com/duckos/data/TelemetryRow.java`

## Dependencies

- `javafx.beans.property.IntegerProperty`, `javafx.beans.property.SimpleIntegerProperty` — arrival, burst, wait, turnaround, and response values.
- `javafx.beans.property.StringProperty`, `javafx.beans.property.SimpleStringProperty` — PID, type, finish, and color key.

## Fields and constants

All nine fields are `private final` JavaFX properties declared with a bean, name, and default value.

- `StringProperty pid` (property `pid`, default `"P1"`) — process identifier.
- `StringProperty type` (property `type`, default `"CPU-Bound"`) — workload label.
- `IntegerProperty arrival` (property `arrival`, default `0`) — arrival tick.
- `IntegerProperty burst` (property `burst`, default `0`) — total CPU burst.
- `StringProperty finish` (property `finish`, default `"0"`) — completion tick with a `τ` suffix applied in the constructor.
- `IntegerProperty wait` (property `wait`, default `0`) — waiting time.
- `IntegerProperty turnaround` (property `turnaround`, default `0`) — turnaround time.
- `IntegerProperty response` (property `response`, default `0`) — response time.
- `StringProperty colorKey` (property `colorKey`, default `"PRIMARY"`) — semantic color identifier.

## API and hooks

- `TelemetryRow(String pid, String type, int arrival, int burst, int finish, int wait, int turnaround, int response, String colorKey)` — public constructor that sets all fields and stores the finish value as `finish + "τ"`.
- `String getPid()` / `StringProperty pidProperty()`.
- `String getType()` / `StringProperty typeProperty()`.
- `int getArrival()` / `IntegerProperty arrivalProperty()`.
- `int getBurst()` / `IntegerProperty burstProperty()`.
- `String getFinish()` / `StringProperty finishProperty()`.
- `int getWait()` / `IntegerProperty waitProperty()`.
- `int getTurnaround()` / `IntegerProperty turnaroundProperty()`.
- `int getResponse()` / `IntegerProperty responseProperty()`.
- `String getColorKey()` / `StringProperty colorKeyProperty()`.

## How it works

`TelemetryRow` is a display-only projection of a finished process's metrics. `SimulationViews.updateStatic` creates one row per process in `SimulationResult.processes()` when the simulation is recomputed. It uses `process.getType().getLabel()` as the type string, `Math.max(0, process.getFinishTick())` as the numeric finish input, and `Math.max(0, ...)` around `waitingTime()`, `turnaroundTime()`, and `responseTime()`, so the `-1` sentinel for unfinished processes is displayed as `0`. The constructor appends the time-unit suffix `τ` to the finish value, making it a formatted string rather than a number.

`SimulationState` exposes the rows through `getTelemetryRows()`. `SimulationCockpitController` binds that list to the telemetry `TableView` and also uses each row's getters when writing the CSV export. The rows are static for a given run; tick changes do not regenerate them.

## Inputs and outputs

- Inputs: PID, type label, arrival, burst, finish tick, wait, turnaround, response, and color key from the constructor.
- Outputs: observable property values for the telemetry table and CSV export fields.

## Events, state, and threading

Rows are mutable through their JavaFX properties and may be observed by external listeners. No listeners are declared inside this class. The list containing the rows is observable in `SimulationViews`; row replacement occurs on recomputation, normally on the JavaFX application thread.

## Invariants and edge cases

- The finish value is always a string with the `τ` suffix after construction; callers must not expect an integer from `getFinish()`.
- The default `finish` of `"0"` lacks the suffix because it is a declaration-time default, not a constructed row.
- No validation is performed on numeric inputs; negative values would be stored as supplied, though `SimulationViews` clamps the values it passes.
- The constructor appends the suffix even if the caller passes a negative finish tick.

## Related files

- `src/main/java/com/duckos/model/state/SimulationViews.java` — creates rows from finished processes.
- `src/main/java/com/duckos/data/ProcessControlBlock.java` — source of type, metrics, and color key.
- `src/main/java/com/duckos/enums/ProcessType.java` — supplies the type label via `getLabel()`.
- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — binds rows to the telemetry table and exports them to CSV.

## Verification

- `FxmlCheck` — would cover this type through the telemetry `TableView` in `SimulationCockpitController`.
