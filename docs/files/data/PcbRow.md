# PcbRow

> JavaFX-backed row model showing one process control block in the queue architecture table.

## Location

`src/main/java/com/duckos/data/PcbRow.java`

## Dependencies

- `javafx.beans.property.IntegerProperty`, `javafx.beans.property.SimpleIntegerProperty` — effective priority and wait ticks.
- `javafx.beans.property.StringProperty`, `javafx.beans.property.SimpleStringProperty` — PID, state, program counter, stack pointer, and color key.

## Fields and constants

All fields are `private final` JavaFX properties declared with a bean, name, and default value.

- `StringProperty pid` (property `pid`, default `"P1"`) — process identifier.
- `StringProperty state` (property `state`, default `"READY_T1"`) — display text for the process state.
- `StringProperty programCounter` (property `programCounter`, default `"0x00400000"`) — formatted program counter value.
- `StringProperty stackPointer` (property `stackPointer`, default `"0x7FFF0000"`) — formatted stack pointer value.
- `IntegerProperty effectivePriority` (property `effectivePriority`, default `1`) — aged priority shown in the table.
- `IntegerProperty waitTicks` (property `waitTicks`, default `0`) — number of ticks the process has waited.
- `StringProperty colorKey` (property `colorKey`, default `"PRIMARY"`) — semantic color identifier.

## API and hooks

- `PcbRow(String pid, String state, String programCounter, String stackPointer, int effectivePriority, int waitTicks, String colorKey)` — public constructor that overwrites all defaults with the supplied values.
- `String getPid()` / `StringProperty pidProperty()`.
- `String getState()` / `StringProperty stateProperty()`.
- `String getProgramCounter()` / `StringProperty programCounterProperty()`.
- `String getStackPointer()` / `StringProperty stackPointerProperty()`.
- `int getEffectivePriority()` / `IntegerProperty effectivePriorityProperty()`.
- `int getWaitTicks()` / `IntegerProperty waitTicksProperty()`.
- `String getColorKey()` / `StringProperty colorKeyProperty()`.

## How it works

`PcbRow` is a display adapter between runtime process data and a JavaFX `TableView`. It stores strings and numbers, not `ProcessState` or `ProcessTier` objects, and contains no scheduling logic, parsing, or formatting of its own.

`SimulationViews.updateDynamic` constructs one row per process in `SimulationResult.processes()`. It uses `SimulationQueries.snapshotAt` to find the snapshot for the current tick and reads `snapshot.states().getOrDefault(pid, ProcessState.NEW)` to derive the state text via `name()`. Program counter and stack pointer strings are synthesized by the view from the process index using `String.format("0x%08X", 0x00400000 + index * 0x1000)` and `String.format("0x%08X", 0x7FFF0000 - index * 0x100)`; the row simply stores them. Effective priority comes from the snapshot's `effectivePriorities` map (falling back to the process's base priority), and wait ticks come from the process's `waitTicks` property.

`QueueArchitectureController` binds `state.getPcbRows()` to the `pcbTable` and maps the seven value properties to the corresponding table columns. The table is rebuilt whenever the simulation tick advances or the configuration changes.

## Inputs and outputs

- Inputs: PID, state text, program counter string, stack pointer string, effective priority, wait ticks, and color key from the constructor.
- Outputs: observable property values used by the PCB table columns.

## Events, state, and threading

The row is mutable through its JavaFX properties and can be observed by attaching listeners to them. No listeners are declared inside the class, and there is no threading logic; the rows are rebuilt by `SimulationViews` on the JavaFX application thread following a `SimulationChange` notification.

## Invariants and edge cases

- Property objects are `final`; their values may be replaced with `set`.
- The constructor performs no validation: negative priorities, null strings, or non-hexadecimal pointer text would be stored unchanged.
- Defaults `"0x00400000"` and `"0x7FFF0000"` mimic typical MIPS-style starting addresses but are purely illustrative placeholders before construction.
- The state text is a snapshot of the enum name at build time; changing a `ProcessControlBlock` state later does not automatically update an existing row.

## Related files

- `src/main/java/com/duckos/data/ProcessControlBlock.java` — runtime process whose data populates the row.
- `src/main/java/com/duckos/model/state/SimulationViews.java` — builds the rows for each tick.
- `src/main/java/com/duckos/data/TickSnapshot.java` — source of state and effective-priority values.
- `src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java` — binds rows to the PCB table.

## Verification

- `FxmlCheck` — would cover this type through the PCB `TableView` in `QueueArchitectureController`.
