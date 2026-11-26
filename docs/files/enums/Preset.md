# Preset

> Enumeration identifying the currently selected workload preset.

## Location

`src/main/java/com/duckos/enums/Preset.java`

## Dependencies

- None. The file declares no imports and uses only the Java language `enum` mechanism.

## Fields and constants

- `BASELINE` — the fixed baseline test case workload.
- `ACTIVE` — the larger active test case workload; also the default preset.
- `CUSTOM` — indicates that the user has modified the workload away from a built-in preset.

## API and hooks

- Implicit `values()` and `valueOf(String)` generated for every Java enum.
- No labels, descriptions, helper methods, or custom `toString()`.

## How it works

`Preset` is a marker enum used by `SimulationState`, which stores the selection in an `ObjectProperty<Preset>` named `preset` with default `Preset.ACTIVE`. Calling `SimulationState.applyPreset(Preset.BASELINE)` or `applyPreset(Preset.ACTIVE)` replaces the process list with the corresponding fixed workload and sets the property to that value. Any direct edit of the process list, such as adding or removing a process, sets the property to `Preset.CUSTOM`. Resetting the state also restores `ACTIVE`.

Both the configuration controller and the cockpit controller read `state.getPreset()` to highlight the matching preset button. There is no behavior in the enum itself; all preset content lives in `SimulationState.applyPreset`.

## Inputs and outputs

- Inputs: none; the enum has no state or parsing methods.
- Outputs: one of the three constants, used for UI selection state and workload choice.

## Events, state, and threading

The enum is immutable and thread-safe. No listeners are declared in this file. Observability comes from the `presetProperty()` in `SimulationState`, whose controller listeners synchronize button styles when the value changes.

## Invariants and edge cases

- Only three values are defined; there is no ordinal-based serialization or mapping elsewhere in the source.
- `CUSTOM` is assigned by state mutation paths, not selected by any built-in workload method.
- Comparisons in the controllers use identity (`==`), which is correct for enum values.

## Related files

- `src/main/java/com/duckos/model/state/SimulationState.java` — owns the preset property and applies preset workloads.
- `src/main/java/com/duckos/controllers/config/TestCaseConfigController.java` — highlights preset buttons and applies presets.
- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — reflects the preset in the cockpit UI.

## Verification

- `StateCheck` — would cover this type through the preset property and `applyPreset` behavior in `SimulationState`.
