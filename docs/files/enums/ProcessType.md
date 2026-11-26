# ProcessType

> Workload classification enum whose label and color key drive display across the simulation views.

## Location

`src/main/java/com/duckos/enums/ProcessType.java`

## Dependencies

- None. The file uses only Java language features and no imports.

## Fields and constants

- `CPU_BOUND("CPU-Bound", "PRIMARY")` — CPU-intensive workload; default type for a new `ProcessControlBlock`.
- `INTERACTIVE("Interactive", "TERTIARY")` — interactive workload.
- `BATCH("Batch", "SECONDARY")` — batch workload.
- `private static final ProcessType[] TYPES` — cached result of `values()`, used by helper methods.
- `private final String label` — human-readable name shown in tables.
- `private final String colorKey` — semantic color identifier used by views.

## API and hooks

- Private constructor `ProcessType(String label, String colorKey)` — assigns the constant's label and color key.
- `static ProcessType[] types()` — returns a clone of `TYPES` so callers cannot mutate the cached array.
- `static ProcessType fromIndex(int index)` — returns `TYPES[Math.floorMod(index, TYPES.length)]`, wrapping negative or oversized indices.
- `String getLabel()` — returns the label.
- `String colorKey()` — returns the color key.
- `@Override String toString()` — returns the label.

## How it works

The enum associates each workload class with presentation metadata. `ProcessControlBlock.setType` uses the supplied type's `colorKey()` to keep the block's `colorKey` property synchronized, and substitutes `CPU_BOUND` when passed null. `SimulationViews.updateStatic` calls `getType().getLabel()` to fill the telemetry table's type column. `TestCaseConfigController` populates its type `ComboBoxTableCell` with `ProcessType.types()` and reacts to edits by setting the selected value on the corresponding `ProcessControlBlock`. `SimulationState.applyPreset` and `addProcess` assign types by index using `ProcessType.fromIndex`, which wraps via `Math.floorMod` (for example, `-1` maps to `BATCH` and `3` maps to `CPU_BOUND`).

`types()` returns a defensive clone so UI code cannot overwrite the cached `TYPES` array. The overridden `toString()` makes the label the default textual representation; code that needs the enum name uses `name()` instead.

## Inputs and outputs

- Inputs: an index for `fromIndex`; a type instance for `getLabel`, `colorKey`, and `toString`.
- Outputs: enum constants, a cloned constant array, label strings, and color keys.

## Events, state, and threading

`ProcessType` is immutable and thread-safe. No listeners are declared in this file. Type changes on a process are observable through `ProcessControlBlock.typeProperty()`, not through the enum.

## Invariants and edge cases

- `TYPES` is initialized once from `values()` and never reassigned.
- `fromIndex` never throws for a finite integer because `Math.floorMod` normalizes the index to `0..2`.
- `types()` protects the internal array from caller mutation.
- The label, not the enum name, is what `toString()` returns; code comparing strings should call `name()` explicitly.
- No validation method maps arbitrary display text back to a type; the UI uses the enum objects directly.

## Related files

- `src/main/java/com/duckos/data/ProcessControlBlock.java` — stores the type and derives its color key.
- `src/main/java/com/duckos/data/TelemetryRow.java` — receives the type label as a display string.
- `src/main/java/com/duckos/model/state/SimulationState.java` — assigns types via `fromIndex`.
- `src/main/java/com/duckos/controllers/config/TestCaseConfigController.java` — edits types with a combo box built from `types()`.

## Verification

- `StateCheck` — would cover this type through process type assignment and derived color keys in `SimulationState` and `ProcessControlBlock`.
- `FxmlCheck` — would cover the type combo box in `TestCaseConfigController`.
