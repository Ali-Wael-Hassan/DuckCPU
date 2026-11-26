# SimulationQueries

> Package-private collection of read-only snapshot lookups and small formatting helpers shared by the state projections.

## Location

`src/main/java/com/duckos/model/state/SimulationQueries.java`

## Dependencies

- `java.util.List` — PID lists passed to `joinPids()` and returned by snapshots.
- `java.util.Optional` — return type of `snapshotAt()`.
- `com.duckos.data.SimulationResult` — supplies the immutable snapshot list.
- `com.duckos.data.TickSnapshot` — immutable per-tick record read by the helpers.

## Fields and constants

- No fields or constants. The class has a private constructor and exposes only static package-private methods; it is a stateless utility.

## API and hooks

- `static Optional<TickSnapshot> snapshotAt(SimulationResult result, int value)` — returns the snapshot at a clamped tick index, or empty when no result or no snapshots exist.
- `static int consecutiveCsTicks(SimulationResult result, int from)` — counts consecutive snapshots from `from` whose `kind()` equals `"CS"`.
- `static String lastRunningPid(SimulationResult result, int from)` — searches backwards from `from` for the most recent real running PID.
- `static String nextRunningPid(SimulationResult result, int from)` — searches forward from `from` for the next snapshot with kind `"PROCESS"`.
- `static String joinPids(List<String> pids)` — joins PIDs with `" + "`, returning `"None"` for an empty list.
- `static String pad(int value)` — formats a tick with a leading zero when it is less than ten.

## How it works

Snapshot lookup is the central operation. `snapshotAt` first returns `Optional.empty()` when `result` is null or `result.snapshots()` is empty. Otherwise it clamps the requested tick with `Math.max(0, Math.min(value, size - 1))` and returns the snapshot at that index. Negative tick values therefore map to the first snapshot and values beyond the end map to the last one, which makes current-tick lookups safe during playback at timeline boundaries.

`consecutiveCsTicks` walks forward from the supplied index and increments a counter while each snapshot's `kind()` is exactly `"CS"`, stopping at the first different kind or at the end of the list. It returns the number of consecutive context-switch ticks. Callers use this to present a remaining context-switch cost; the method assumes `from` is a valid, non-negative index into the snapshot list.

`lastRunningPid` starts at `Math.min(from, size - 1)` and walks backwards to zero. It ignores null PIDs and the sentinel PIDs `"CS"` and `"IDLE"`, returning the first real PID found or the em-dash string `"—"` when none exists. An empty snapshot list makes the start index `-1`, so the loop is skipped and the sentinel is returned.

`nextRunningPid` starts at `Math.max(0, from)` and walks forward. It returns `runningPid()` of the first snapshot whose `kind()` is `"PROCESS"`, otherwise `"—"`. Together with `lastRunningPid`, it lets the active-core labels describe a context switch as a handoff from one process to another.

`joinPids` is a display helper: an empty list becomes `"None"`, and a non-empty list is joined with `" + "`. `pad` is a clock helper that prefixes `"0"` for values below ten and otherwise uses `Integer.toString`.

## Inputs and outputs

- Inputs: a `SimulationResult`, tick indices, and lists of PID strings.
- Outputs: an `Optional<TickSnapshot>`, an integer count, formatted strings for PID lists and ticks, and the sentinel values `"—"` or `"None"` when no match exists.

## Events, state, and threading

The class is immutable and stateless: it holds no observable properties, registers no listeners, and emits no events. All methods are pure reads of the supplied result. It has no synchronization and no threading requirements beyond those of the caller; the snapshots it reads are immutable lists produced by `Scheduler.finish`.

## Invariants and edge cases

- `snapshotAt` clamps both ends, so an out-of-range tick never throws for a non-empty result.
- A null result or empty snapshot list yields `Optional.empty()` from `snapshotAt`, `0` from `consecutiveCsTicks`, and `"—"` from the PID searches.
- `consecutiveCsTicks` does not clamp or validate `from`; a negative index throws, while an index past the end returns zero.
- `lastRunningPid` and `nextRunningPid` deliberately treat `"CS"` and `"IDLE"` as non-process markers; only `"PROCESS"` snapshots are forward matches.
- Formatting is display-only and does not alter the simulation result.

## Related files

- `src/main/java/com/duckos/model/state/SimulationTexts.java` — calls these helpers for nearly every tick-dependent label.
- `src/main/java/com/duckos/model/state/SimulationViews.java` — uses `snapshotAt` to build per-tick observable rows.
- `src/main/java/com/duckos/data/SimulationResult.java` — supplies the immutable snapshot list.
- `src/main/java/com/duckos/data/TickSnapshot.java` — record whose fields the helpers inspect.

## Verification

- None — no `StateCheck`, `CommandStateCheck`, or `FxmlCheck` harness sources are present in this repository.
