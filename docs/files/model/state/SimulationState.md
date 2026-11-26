# SimulationState

> Singleton in-memory source of truth that owns configuration, the canonical process list, the computed simulation result, playback tick, and change notifications.

## Location

`src/main/java/com/duckos/model/state/SimulationState.java`

## Dependencies

- `com.duckos.enums.Algorithm` — `ACS` selects `AdaptiveContainerScheduler`, anything else selects `PreemptiveSJF`.
- `com.duckos.data.DemotionMatrixRow`, `HeapEntry`, `PcbRow`, `QueueEntry`, `TelemetryRow`, `TimelineSegment` — row types exposed through observable lists.
- `com.duckos.enums.Preset` — preset identifier (`BASELINE`, `ACTIVE`, `CUSTOM`).
- `com.duckos.data.ProcessControlBlock` — canonical config inputs and runtime process specs.
- `com.duckos.enums.ProcessType` — used when creating default, random, and added processes.
- `com.duckos.enums.SimulationChange` — enum sent to change listeners (`CONFIG`, `TICK`, `RESET`).
- `com.duckos.data.SimulationConfig` — immutable scheduler input.
- `com.duckos.data.SimulationResult` — stored output of the last scheduler run.
- `com.duckos.model.scheduler.Scheduler`, `AdaptiveContainerScheduler`, `PreemptiveSJF` — simulation back end.
- `java.util.ArrayDeque`, `ArrayList`, `Deque`, `List` — undo/redo stacks, spec copy, listener snapshot.
- `java.util.Random` — randomizes workloads and generates added processes.
- `java.util.function.Consumer` — change-listener callback type.
- JavaFX: `BooleanProperty`, `IntegerProperty`, `ObjectProperty`, `StringProperty` and their `Simple*` implementations; `FXCollections`, `ListChangeListener`, `ObservableList`.

## Fields and constants

- `DEFAULT_QUANTUM = 3`, `MIN_QUANTUM = 1`, `MAX_QUANTUM = 32` — default and bounds for `quantum`.
- `DEFAULT_CONTEXT_SWITCH = 1`, `MIN_CONTEXT_SWITCH = 0`, `MAX_CONTEXT_SWITCH = 16` — default and bounds for `contextSwitch`.
- `DEFAULT_AGING_DIVISOR = 4`, `MIN_AGING_DIVISOR = 1`, `MAX_AGING_DIVISOR = 64` — default and bounds for `agingDivisor`.
- `DEFAULT_TICK = 11`, `DEFAULT_MAX_TICK = 20` — initial playback tick and timeline extent.
- `DEFAULT_WORKLOAD = "TC-02 (CS=1, Active)"`, `TEST_CASE_ONE_WORKLOAD = "TC-01 (CS=0)"`, `CUSTOM_WORKLOAD = "Custom Workload"` — labels for preset and user-defined workloads.
- `RANDOM` — shared `Random` used by `randomizeWorkload()` and `addProcess()`.
- `INSTANCE` — eagerly created singleton; `getInstance()` returns it.
- `texts`, `views` — owned `SimulationTexts` and `SimulationViews` helpers.
- `changeListeners` — `List<Consumer<SimulationChange>>`; listeners notified of config, tick, and reset events.
- `undoStack`, `redoStack` — `Deque<Integer>` of previous and next ticks.
- `canUndo`, `canRedo` — `BooleanProperty` flags mirrored from stack emptiness.
- `initializing` — suppresses tick notifications and history clearing during construction.
- `result` — current `SimulationResult`, replaced by every recompute.
- `algorithm`, `quantum`, `contextSwitch`, `agingDivisor`, `tick`, `maxTick`, `running`, `preset`, `workload` — JavaFX configuration properties with bean names matching their field names.
- `processes` — `ObservableList<ProcessControlBlock>`; the canonical input list owned by the config page.

## API and hooks

- `static SimulationState getInstance()` — returns the singleton. There is no public constructor; the constructor is private.
- `void addChangeListener(Consumer<SimulationChange> listener)` — registers a listener, removing any prior registration of the same instance first.
- `void removeChangeListener(Consumer<SimulationChange> listener)` — unregisters a listener.
- `void resetDefaults()` — restores algorithm, quantum, context switch, aging divisor, tick, running flag, then applies the `ACTIVE` preset.
- `void applyPreset(Preset value)` — sets the preset and preset-specific process list, numeric values, and workload label. `BASELINE` loads test case 1 with CS=0; `ACTIVE` loads test case 2 with CS=1; `CUSTOM` only changes the label.
- `void markCustom()` — switches preset to `CUSTOM` and sets the custom workload label without changing numeric values.
- `void randomizeWorkload()` — assigns arrival, burst, priority, and type to every existing process, then marks custom.
- `void addProcess()` — appends a new process with the first unused `P<n>` PID and random values.
- `void removeProcess(ProcessControlBlock process)` — removes a process only when more than one remains; marks custom.
- `void advanceTick()` — advances one tick up to `max(maxTick, timelineSpan)`, otherwise stops playback.
- `void stepBack()`, `void stepForward()` — delegate to `undo()`, or to `redo()` followed by `advanceTick()` when redo is empty.
- `boolean undo()`, `boolean redo()` — move through recorded tick history.
- `void clearTickHistory()`, `boolean canUndo()`, `BooleanProperty canUndoProperty()`, `boolean canRedo()`, `BooleanProperty canRedoProperty()`.
- `void resetTick()` — clears history, sets tick to zero, stops playback, emits `RESET`.
- `void applyTick(int value)` — sets a clamped tick without recording history.
- `void setTick(int value)` — sets a clamped tick and records history via `applyTickWithHistory`.
- Property accessors and getters/setters for `algorithm`, `quantum`, `contextSwitch`, `agingDivisor`, `tick`, `maxTick`, `running`, `preset`, `workload`; numeric setters clamp into the declared ranges.
- `int getTimelineSpan()`, `IntegerProperty timelineSpanProperty()`, `SimulationResult getResult()`, `ObservableList<ProcessControlBlock> getProcesses()`.
- Observable list getters: `getTimelineSegments()`, `getTelemetryRows()`, `getDemotionRows()`, `getRingSlots()`, `getTier1Entries()`, `getTier2Entries()`, `getHeapEntries()`, `getPcbRows()`.
- String property accessors forwarding all labels from `SimulationTexts`, including clock, algorithm, parameter badge, formula, workload, max tick, throughput, average metrics and notes, CS cost, active-core labels, ring and heap labels, demotion labels, and Q suggestions.

## How it works

Singleton initialization happens at class load: `INSTANCE` is created by the private constructor. The constructor attaches a `ListChangeListener` to `processes` and property listeners to `algorithm`, `quantum`, `contextSwitch`, and `agingDivisor`, all of which call `recompute()`. The `tick` listener returns immediately while `initializing` is true; otherwise it calls `refreshTickViews()` and notifies `SimulationChange.TICK`. The `workload` and `preset` listeners only call `texts.update(this)`. The constructor then calls `resetDefaults()`, which applies `ACTIVE` and replaces the process list with test case 2. It flips `initializing` to false and calls `recompute()` once more. While initializing, `recompute()` still updates views and texts but skips history clearing and `CONFIG` notification. The early guard `result == null && initializing && processes.isEmpty()` prevents a computation before the default processes are in place.

`applyPreset` writes both numeric settings and the process list before calling `recompute()`. `BASELINE` installs test case 1: P1 `(0, 4, priority 2)`, P2 `(1, 7, priority 3)`, and P3 `(3, 2, priority 1)` with Q=3 and CS=0. `ACTIVE` installs test case 2: P1 `(0, 5, priority 4)`, P2 `(1, 6, priority 2)`, and P3 `(4, 4, priority 3)` with Q=3 and CS=1.

The recompute pipeline is centralized in `recompute()`. It builds a `SimulationConfig` from the four numeric/enum settings, chooses `AdaptiveContainerScheduler` when `getAlgorithm() == Algorithm.ACS` and `PreemptiveSJF` otherwise, and calls `simulate(new ArrayList<>(processes))` so the scheduler works on a snapshot list. The returned `SimulationResult` is stored. `views.updateStatic(result, maxTick.get())` rebuilds the result-level projections, `texts.updateMetrics(this)` rebuilds result-wide metric labels, and `refreshTickViews()` updates the current-tick labels and lists. When not initializing, recompute also clears tick history and emits `SimulationChange.CONFIG`.

Listeners are held in `changeListeners`. `addChangeListener` removes an existing equal listener before adding, so a given `Consumer` instance is registered at most once. `notifyChangeListeners` iterates `List.copyOf(changeListeners)`, allowing listeners to add or remove listeners during a callback without a `ConcurrentModificationException`. Notifications are emitted for `CONFIG` (recompute), `TICK` (tick property change), and `RESET` (`resetTick()`). Setting `running` does not emit a change event.

Undo/redo stores only tick integers. `applyTickWithHistory(value)` clamps the target, returns if it equals the current tick, pushes the current tick onto `undoStack`, clears `redoStack`, applies the target, and refreshes the flags. `undo()` pops the previous tick, pushes the current tick to `redoStack`, applies the popped tick directly (without pushing history again), and refreshes flags. `redo()` is symmetric. `stepBack()` delegates to `undo()`; `stepForward()` tries `redo()` and falls back to `advanceTick()`. `applyTick(int)` and `resetTick()` intentionally bypass history recording; `clearTickHistory()` empties both stacks. `refreshHistory()` sets `canUndo` and `canRedo` from stack emptiness.

Tick clamping is `clampTick(value) = max(0, min(max(maxTick, getTimelineSpan()), value))`. `getTimelineSpan()` delegates to `views.timelineSpanProperty()`, which `updateStatic` sets to `max(maxTick, result.totalTicks())`. Therefore the tick can range over the padded timeline even when it exceeds `maxTick`. `advanceTick()` uses the same upper bound and stops playback with `setRunning(false)` when the current tick reaches it. `setQuantum`, `setContextSwitch`, and `setAgingDivisor` clamp their inputs to the declared min/max before setting the property; `setTick` uses `applyTickWithHistory`.

## Inputs and outputs

- Inputs: configuration mutations through the public setters and properties, process-list edits through `getProcesses()`, preset and randomization commands, tick movement commands (`applyTick`, `setTick`, `advanceTick`, `stepBack`, `stepForward`, `resetTick`), and listener registration.
- Outputs: a stored `SimulationResult`, observable lists of view rows, observable string labels, `canUndo`/`canRedo` flags, and `SimulationChange` notifications delivered to registered consumers.

## Events, state, and threading

State lives in JavaFX `ObservableList`s and properties, so controllers bind to it directly. `recompute()` runs synchronously on the calling thread and mutates the `views` and `texts` helpers in place via `setAll` and property `set` calls, which emit their own JavaFX change events. Change listeners are invoked synchronously in registration order over a copied list. The class performs no locking, synchronization, or platform-thread handoff; it assumes configuration and playback commands arrive on the JavaFX application thread. The scheduler runs to completion inside `recompute()`, so a large process set blocks the caller. The static `Random` is shared across all uses.

## Invariants and edge cases

- `removeProcess` keeps at least one process; `addProcess` scans existing PIDs to avoid duplicates.
- Numeric setters clamp to `[1,32]` for quantum, `[0,16]` for context switch, and `[1,64]` for aging divisor; `SimulationConfig` independently enforces the same lower bounds.
- `maxTick` and `running` have no listeners of their own: changing `maxTick` alone affects clamping and label text immediately but does not recompute or re-pad the timeline until another configuration change triggers recompute.
- `applyTick` clamps but does not record history; `setTick` does, so programmatic scrubbing and user stepping differ.
- Configuration changes clear undo/redo history because snapshots belong to the previous result; tick changes do not.
- The tick listener is suppressed during construction, so initialization does not emit `TICK`.
- `getResult()` may be non-null only after the first recompute; helpers guard against a null result.
- `addChangeListener` treats listener identity as the key, so lambda instances must be retained for removal.

## Related files

- `src/main/java/com/duckos/model/state/SimulationViews.java` — builds the observable lists returned by the `get*` list accessors and the timeline span used for clamping.
- `src/main/java/com/duckos/model/state/SimulationTexts.java` — owns all `StringProperty` labels exposed by this class.
- `src/main/java/com/duckos/model/state/SimulationQueries.java` — shared snapshot lookups used by the two helpers.
- `src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java` — ACS simulation back end.
- `src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java` — SJF simulation back end.
- `src/main/java/com/duckos/data/SimulationConfig.java` — immutable config built by `recompute()`.
- `src/main/java/com/duckos/data/ProcessControlBlock.java` — canonical process input and runtime template.
- `src/main/java/com/duckos/enums/SimulationChange.java` — notification enum.
- `src/main/java/com/duckos/controllers/cockpit/CockpitPlayback.java` — playback driver that advances the tick.
- `src/main/java/com/duckos/controllers/config/TestCaseConfigController.java` — config page that edits the canonical process list.

## Verification

- None — no `StateCheck`, `CommandStateCheck`, or `FxmlCheck` harness sources are present in this repository.
