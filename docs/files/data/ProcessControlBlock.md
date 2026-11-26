# ProcessControlBlock

> Process control block that serves as both editable configuration input and mutable runtime state for a scheduler run.

## Location

`src/main/java/com/duckos/data/ProcessControlBlock.java`

## Dependencies

- `javafx.beans.property.IntegerProperty`, `javafx.beans.property.SimpleIntegerProperty` — numeric configuration and runtime values.
- `javafx.beans.property.ObjectProperty`, `javafx.beans.property.SimpleObjectProperty` — typed `ProcessType`, `ProcessState`, and `ProcessTier` values.
- `javafx.beans.property.StringProperty`, `javafx.beans.property.SimpleStringProperty` — PID, labels, reason text, and color key.
- `ProcessType` — workload class and source of the default color key.
- `ProcessState` — lifecycle state value.
- `ProcessTier` — scheduler tier value.

## Fields and constants

Configuration fields are `private final` JavaFX properties declared with defaults.

- `StringProperty pid` (property `pid`, default `"P1"`) — process identifier.
- `StringProperty tierLabel` (property `tierLabel`, default `"TIER 1 (Q0)"`) — display label for the assigned queue/tier.
- `IntegerProperty arrival` (property `arrival`, default `0`) — arrival tick.
- `IntegerProperty burst` (property `burst`, default `1`) — total CPU burst; the denominator used in waiting-time calculation.
- `IntegerProperty priority` (property `priority`, default `1`) — base priority, clamped to 1–10.
- `ObjectProperty<ProcessType> type` (property `type`, default `ProcessType.CPU_BOUND`) — workload class.
- `StringProperty colorKey` (property `colorKey`, default `"PRIMARY"`) — semantic color, kept in sync with `type`.

Runtime fields are also `private final` JavaFX properties.

- `IntegerProperty remaining` (property `remaining`, default `1`) — CPU ticks still to execute.
- `IntegerProperty sliceUsed` (property `sliceUsed`, default `0`) — ticks consumed in the current time slice.
- `IntegerProperty firstRunTick` (property `firstRunTick`, default `-1`) — tick of first execution, `-1` if never run.
- `IntegerProperty finishTick` (property `finishTick`, default `-1`) — tick of completion, `-1` if unfinished.
- `IntegerProperty tier2EntryTick` (property `tier2EntryTick`, default `-1`) — tick the process entered Tier 2, `-1` otherwise.
- `IntegerProperty demotionTick` (property `demotionTick`, default `-1`) — tick at which demotion occurred, `-1` otherwise.
- `IntegerProperty waitTicks` (property `waitTicks`, default `0`) — accumulated waiting ticks.
- `ObjectProperty<ProcessState> state` (property `state`, default `ProcessState.NEW`) — current lifecycle state.
- `ObjectProperty<ProcessTier> tier` (property `tier`, default `ProcessTier.T1`) — current scheduler tier.
- `StringProperty demotionReason` (property `demotionReason`, default `""`) — textual reason for demotion.

Additional non-property state:

- `private int agingTick` — plain integer holding the tick used when computing effective priority; default `0`.

## API and hooks

- `ProcessControlBlock()` — no-argument constructor that leaves all fields at their declared defaults.
- `ProcessControlBlock(String pid, int arrival, int burst, int priority, ProcessType type)` — sets configuration fields directly through the properties, calls `setType(type)`, and sets `remaining` to the supplied burst.
- `ProcessControlBlock copy()` — creates a new block with the same PID, arrival, burst, priority, type, and tier label; runtime fields of the copy remain at defaults.
- `void resetRuntime()` — restores all runtime fields to defaults and sets `remaining` to `Math.max(1, getBurst())`.
- `int responseTime()` — `-1` if the process never ran, otherwise `Math.max(0, firstRunTick - arrival)`.
- `int turnaroundTime()` — `-1` if unfinished, otherwise `Math.max(0, finishTick - arrival)`.
- `int waitingTime()` — `-1` if unfinished, otherwise `Math.max(0, finishTick - arrival - burst)`.
- `int effectivePriority(int agingDivisor)` — `priority - wait / Math.max(1, agingDivisor)`, where `wait` is `0` when `tier2EntryTick < 0`, otherwise `Math.max(0, agingTick - tier2EntryTick)`.
- `void setAgingTick(int value)` — sets the plain `agingTick` field used by `effectivePriority`.
- Getters/setters/property accessors: `pid`, `tierLabel`, `arrival`, `burst`, `priority`, `type`, `remaining`, `sliceUsed`, `firstRunTick`, `finishTick`, `tier2EntryTick`, `demotionTick`, `waitTicks`, `state`, `tier`, and `demotionReason` each have `getX`, `setX`, and `xProperty`. `colorKey` has only `getColorKey()`; it is updated indirectly by `setType`.

## How it works

The class separates configuration inputs from per-run runtime state. `SimulationState` keeps an `ObservableList<ProcessControlBlock>` as the editable workload; the configuration controller binds its table columns to the configuration properties and edits them through integer and combo-box cell factories. The same object type is then reused as the runtime state carrier: `Scheduler.runtimeCopies` calls `copy()` followed by `resetRuntime()` for each spec so simulation never mutates the user's configured processes.

Setters enforce domain bounds. `setArrival` clamps to at least `0`, `setBurst` to at least `1`, `setPriority` to the inclusive range `1–10`, and `setRemaining`, `setSliceUsed`, and `setWaitTicks` to at least `0`. The parameterized constructor writes `arrival`, `burst`, and `priority` through the property objects directly, so those bounds are not applied on that path. `setType` substitutes `ProcessType.CPU_BOUND` for a null argument and also assigns `selected.colorKey()` to `colorKey`, making the color follow the workload class.

The derived metric methods return `-1` as a sentinel when the required lifecycle tick is missing and clamp all results to at least `0`. `effectivePriority(int)` implements aging only after Tier 2 entry: `agingTick` is supplied by the scheduler for the current tick, waits are measured from `tier2EntryTick`, and division is guarded by `Math.max(1, agingDivisor)` so a zero or negative divisor cannot cause division by zero. Notably, `effectivePriority` does not itself check whether the process is currently running in Tier 2; `Scheduler.effectivePriorities` applies that additional rule when building snapshot maps.

`Scheduler.finish` calls `waitingTime`, `turnaroundTime`, and `responseTime` on processes with a `finishTick >= 0` to compute the averages stored in `SimulationResult`. `SimulationViews` reads a process's PID, type label, color key, and wait ticks to populate telemetry, heap, PCB, and queue display rows. `CockpitRenderer` also iterates these blocks when rendering state descriptions.

## Inputs and outputs

- Inputs: constructor arguments for PID, arrival, burst, priority, and type; setter calls for all observable properties; `setAgingTick` from the scheduler.
- Outputs: observable configuration and runtime values, derived timing metrics, effective priority, and a copied runtime instance used by schedulers.

## Events, state, and threading

This is a mutable JavaFX bean. Every configuration and runtime value except `agingTick` is an observable property, so listeners on `SimulationState`'s process list and table bindings react to edits. The class registers no listeners of its own and emits no custom events. `agingTick` is a plain field and is therefore not observable. As with other JavaFX properties, mutation should occur on the JavaFX application thread when the object is bound to UI controls; scheduler execution operates on copies, not on the displayed instances.

## Invariants and edge cases

- `finishTick`, `firstRunTick`, `tier2EntryTick`, and `demotionTick` use `-1` as "not set"; derived metrics rely on that sentinel.
- `Math.max(0, ...)` in the metric formulas prevents negative results when tick ordering is inconsistent.
- Waiting time assumes the burst equals the actual executed time; if a process is demoted or preempted, the formula still subtracts the configured burst.
- `copy()` preserves configuration and tier label only; all runtime progress is intentionally dropped.
- `setState` and `setTier` do not reject null, while `setType` does.
- `effectivePriority` can return a value below `1` for long waits; no lower bound is applied in this class.
- Integer division truncates the aging term `wait / agingDivisor`.

## Related files

- `src/main/java/com/duckos/enums/ProcessType.java` — provides type labels, color keys, and null-safe defaulting.
- `src/main/java/com/duckos/enums/ProcessState.java` — lifecycle enum for the `state` property.
- `src/main/java/com/duckos/enums/ProcessTier.java` — tier enum for the `tier` property.
- `src/main/java/com/duckos/model/scheduler/Scheduler.java` — creates runtime copies, computes effective priorities, and aggregates metrics.
- `src/main/java/com/duckos/model/state/SimulationState.java` — owns the editable process list and preset/workload mutation.
- `src/main/java/com/duckos/controllers/config/TestCaseConfigController.java` — binds and edits configuration fields in the process table.

## Verification

- `StateCheck` — would cover this type through process-list state, setters, derived metrics, and runtime copies.
- `FxmlCheck` — would cover the property bindings used by the configuration table.
