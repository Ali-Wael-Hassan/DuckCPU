# DemotionMatrixRow

> JavaFX-backed row model for one tick of the heuristic demotion matrix displayed in the queue architecture view.

## Location

`src/main/java/com/duckos/data/DemotionMatrixRow.java`

## Dependencies

- `java.util.StringJoiner` — builds the comma-separated Tier 2 queue cell.
- `javafx.beans.property.IntegerProperty`, `javafx.beans.property.SimpleIntegerProperty` — tick value.
- `javafx.beans.property.StringProperty`, `javafx.beans.property.SimpleStringProperty` — text cells.
- `TickSnapshot` — source object for the `from(TickSnapshot)` factory.

## Fields and constants

All fields are `private final` JavaFX properties created with the row as bean and a matching property name.

- `IntegerProperty tick` (property `tick`) — simulation tick represented by the row.
- `StringProperty running` (property `running`) — PID of the process running at that tick.
- `StringProperty tier1Queue` (property `tier1Queue`) — formatted contents of the Tier 1 queue.
- `StringProperty tier2Queue` (property `tier2Queue`) — formatted contents of the Tier 2 queue.
- `StringProperty demoted` (property `demoted`) — PID demoted at that tick.
- `StringProperty aging` (property `aging`) — formatted aging bonuses for waiting Tier 2 processes.
- `StringProperty decision` (property `decision`) — scheduler decision text for that tick.

## API and hooks

- `DemotionMatrixRow(int tick, String running, String tier1Queue, String tier2Queue, String demoted, String aging, String decision)` — public constructor that initializes each property with the supplied value.
- `static DemotionMatrixRow from(TickSnapshot snapshot)` — derives a display row from one immutable scheduler snapshot.
- `int getTick()` / `IntegerProperty tickProperty()`.
- `String getRunning()` / `StringProperty runningProperty()`.
- `String getTier1Queue()` / `StringProperty tier1QueueProperty()`.
- `String getTier2Queue()` / `StringProperty tier2QueueProperty()`.
- `String getDemoted()` / `StringProperty demotedProperty()`.
- `String getAging()` / `StringProperty agingProperty()`.
- `String getDecision()` / `StringProperty decisionProperty()`.

## How it works

The constructor binds each value to a `SimpleIntegerProperty` or `SimpleStringProperty` whose bean is the row itself, so table columns can use the corresponding property getters for observable display.

`from(TickSnapshot)` formats the snapshot into human-readable cells. For Tier 2 it iterates `snapshot.tier2Pids()` in order and, for each PID, looks up its effective priority via `snapshot.effectivePriorities().getOrDefault(pid, 0)` and its Tier 2 wait via `snapshot.tier2Waits().getOrDefault(pid, 0)`. Each entry is appended to a `StringJoiner` with the exact form `pid(wWAIT→PPRIORITY)`. In parallel, every PID with `wait > 0` contributes `pid +WAITτ` to an aging string; entries are separated by `·`. The final row uses `snapshot.tick()` for `tick`, `snapshot.runningPid()` for `running`, `"—"` when Tier 1 is empty, `"—"` when the Tier 2 joiner is empty, `snapshot.demotedPid()` for `demoted`, `"—"` when no aging entry was produced, and `snapshot.decision()` for `decision`.

`Scheduler.finish` maps every emitted `TickSnapshot` through `DemotionMatrixRow::from` to build the `demotionMatrix` list of a `SimulationResult`. `SimulationViews` stores these rows in an `ObservableList<DemotionMatrixRow>` exposed as `demotionRows()`, and `QueueArchitectureController` binds that list to a `TableView` with columns for tick, running, Tier 1, Tier 2, demoted, aging, and decision. No scheduler logic is performed in this class; it only formats snapshot data.

## Inputs and outputs

- Inputs: individual tick, PID, queue, demotion, aging, and decision strings via the constructor; or a `TickSnapshot` via `from`.
- Outputs: observable property values consumed by JavaFX table columns; the formatted matrix rows stored in `SimulationResult.demotionMatrix`.

## Events, state, and threading

Rows are mutable through their JavaFX properties: callers may call the property objects' `set` methods, and listeners attached to those properties observe changes. The class itself declares no listeners and no change-notification logic. Like other JavaFX property classes, instances are intended for the JavaFX application thread, not concurrent cross-thread mutation.

## Invariants and edge cases

- Property names and bean references are fixed at construction; the property objects themselves are `final`.
- Missing snapshot map keys default to `0`, so a Tier 2 PID absent from `effectivePriorities` or `tier2Waits` still renders with zero values.
- Empty Tier 1, empty Tier 2, and zero-wait aging all render as the em dash placeholder `"—"`.
- The `from` factory preserves snapshot iteration order; it does not sort PIDs.
- Null strings passed to the constructor are accepted by JavaFX properties unless a caller later rejects them downstream.

## Related files

- `src/main/java/com/duckos/data/TickSnapshot.java` — immutable per-tick source transformed by `from`.
- `src/main/java/com/duckos/data/SimulationResult.java` — holds the list of all demotion rows from a run.
- `src/main/java/com/duckos/model/state/SimulationViews.java` — converts result snapshots into observable row lists.
- `src/main/java/com/duckos/model/scheduler/Scheduler.java` — creates rows with `DemotionMatrixRow::from` in `finish`.
- `src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java` — binds these rows to the matrix table.

## Verification

- `FxmlCheck` — would cover this type through the demotion matrix `TableView` columns in `QueueArchitectureController`.
