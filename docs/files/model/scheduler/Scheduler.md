# Scheduler

> Abstract standalone scheduler contract that turns configuration and process specs into a complete simulation result.

## Location

`src/main/java/com/duckos/model/scheduler/Scheduler.java`

## Dependencies

- `com.duckos.data.DemotionMatrixRow` — built from each emitted snapshot.
- `com.duckos.data.ProcessControlBlock` — config specs, runtime copies, and metric computation.
- `com.duckos.enums.ProcessState`, `ProcessTier` — state classification in snapshots and aging rules.
- `com.duckos.data.SimulationConfig` — immutable configuration held in `config`.
- `com.duckos.data.SimulationResult` — final return value.
- `com.duckos.data.TickSnapshot` — immutable per-tick record emitted by implementations.
- `com.duckos.data.TimelineSegment` — compressed timeline output.
- `java.util.ArrayList`, `HashMap`, `List`, `Map` — slot and snapshot assembly and map copies.

## Fields and constants

- `KIND_PROCESS = "PROCESS"`, `KIND_CONTEXT_SWITCH = "CS"`, `KIND_IDLE = "IDLE"` — protected kind strings used in slots, snapshots, and segment labels.
- `COLOR_ERROR = "ERROR"`, `COLOR_SURFACE = "SURFACE"` — protected color keys for context-switch and idle slots.
- `DETAIL_PREFIX = "arr "` — private prefix for process-slot details.
- `config` — protected `final SimulationConfig` supplied by the constructor and read by subclasses.
- `TickSlot` — protected record with components `tick`, `kind`, `pid`, `detail`, `colorKey`; the per-tick unit later compressed into timeline segments.

## API and hooks

- `protected Scheduler(SimulationConfig config)` — stores the config; the class is abstract and cannot be instantiated directly.
- `public abstract SimulationResult simulate(List<ProcessControlBlock> specs)` — the only abstract contract method; implementations must return a complete result.
- `protected static TickSlot processSlot(int tick, ProcessControlBlock process, int remaining)`.
- `protected static TickSlot contextSwitchSlot(int tick, String from, String to)`.
- `protected static TickSlot idleSlot(int tick)`.
- `protected static List<ProcessControlBlock> runtimeCopies(List<ProcessControlBlock> specs)`.
- `protected static int safetyLimit(List<ProcessControlBlock> processes, SimulationConfig config)`.
- `protected static Map<String, Integer> effectivePriorities(List<ProcessControlBlock> processes, int agingDivisor, int tick)`.
- `protected static TickSnapshot snapshot(int tick, String kind, String runningPid, List<ProcessControlBlock> runtime, Map<String, Integer> effective, Map<String, Integer> tier2Waits, String demoted, String reason, String decision)`.
- `protected SimulationResult finish(List<ProcessControlBlock> runtime, List<TickSlot> slots, List<TickSnapshot> snapshots, int contextSwitches)`.
- `private List<TimelineSegment> compress(List<TickSlot> slots)` — used only by `finish`.

## How it works

The contract is standalone: an implementation receives only a `SimulationConfig` and a list of process specs, then returns a `SimulationResult`. It has no dependency on JavaFX state, controllers, or the singleton `SimulationState`; all presentation concerns stay outside.

`TickSlot` is a small protected record describing one tick. `processSlot` builds detail text as `"arr <arrival>τ · <type label> · rem <remaining>τ"`, uses kind `"PROCESS"`, the process PID, and the process color key. `contextSwitchSlot` uses kind `"CS"`, PID `"CS"`, detail `"Switch <from> → <to>"`, and color key `"ERROR"`. `idleSlot` uses kind `"IDLE"`, PID `"IDLE"`, detail `"No ready process"`, and color key `"SURFACE"`.

`runtimeCopies` calls `copy()` on every spec and then `resetRuntime()`, producing independent runtime PCBs. This keeps the caller's canonical process list untouched while simulations run. `safetyLimit` computes `(sum of bursts + 1) * (contextSwitch + quantum + 2) + maxArrival + 64`, giving implementations a generous upper bound for their tick loop; an empty process list uses `maxArrival = 0`.

`effectivePriorities` returns a map only for processes whose tier is `T2`. A process in `RUNNING_T2` is frozen at its base priority so that the active Tier 2 process never appears to gain priority while holding the core. For other Tier 2 processes, wait is `tier2EntryTick < 0 ? 0 : max(0, tick - tier2EntryTick)` and the effective value is `priority - wait / max(1, agingDivisor)`, using integer division.

`snapshot` builds immutable Tier 1 and Tier 2 PID lists by examining each runtime process's state: `READY_T1`/`RUNNING_T1` go to Tier 1, `READY_T2`/`RUNNING_T2` go to Tier 2. It collects all PID-to-state entries and returns a `TickSnapshot` using `List.copyOf` and `Map.copyOf`, with the supplied demotion, reason, decision, effective priorities, and Tier 2 waits.

`finish` assembles the result. `compress` merges adjacent slots with equal `kind()`, `pid()`, and `detail()` (color key is not compared) into one `TimelineSegment` starting at the first slot's tick with length `end - first.tick`. The demotion matrix is derived by mapping `DemotionMatrixRow::from` over snapshots. Context-switch ticks are counted from slots with kind `"CS"`, while `contextSwitches` is the separate count supplied by the implementation. Waiting, turnaround, and response are summed only over processes with `finishTick() >= 0`, divided by `max(1, completed)`; unfinished processes therefore do not dilute the averages. The returned `SimulationResult` carries `slots.size()` as `totalTicks`.

## Inputs and outputs

- Inputs: a `SimulationConfig` at construction, and a list of process specs to `simulate`.
- Outputs: a `SimulationResult` containing a compressed timeline, one snapshot per tick, a demotion matrix, runtime PCBs, tick/switch counts, and average metrics. Helper outputs include `TickSlot`s, runtime copies, safety limit, and effective-priority maps.

## Events, state, and threading

The base class holds one immutable `config` field and emits no events; it has no observable properties, listeners, or state mutations of its own. `simulate` is a synchronous call on the caller's thread. The only mutation in the base helpers is on the runtime copies created by `runtimeCopies`; caller-owned specs are never changed. Subclasses are expected to follow the same pattern. There is no synchronization, so concurrent calls with shared mutable spec objects are not supported.

## Invariants and edge cases

- `simulate` must be implemented by every concrete subclass; the base class provides no default algorithm.
- `runtimeCopies` resets all runtime fields, so previous simulation state cannot leak into a new run.
- `safetyLimit` is deliberately generous and includes arrival time and a constant margin; the loop bound prevents non-terminating simulations.
- `effectivePriorities` excludes Tier 1 processes entirely and freezes a running Tier 2 process.
- `snapshot` copies all lists and maps, so later runtime mutation does not alter emitted snapshots.
- Averages divide by at least one, avoiding division by zero when no process completes.
- `compress` compares kind, PID, and detail but not color key; a color change alone does not split a segment.

## Related files

- `src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java` — concrete ACS implementation using these helpers.
- `src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java` — concrete SRTF implementation using these helpers.
- `src/main/java/com/duckos/data/SimulationConfig.java` — immutable config record.
- `src/main/java/com/duckos/data/SimulationResult.java` — result assembled by `finish`.
- `src/main/java/com/duckos/data/TickSnapshot.java` — record built by `snapshot`.
- `src/main/java/com/duckos/data/TimelineSegment.java` — segment type produced by `compress`.
- `src/main/java/com/duckos/data/ProcessControlBlock.java` — spec and runtime type.

## Verification

- None — no `StateCheck`, `CommandStateCheck`, or `FxmlCheck` harness sources are present in this repository.
