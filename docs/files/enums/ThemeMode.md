# ThemeMode

> Enumeration of the four user-selectable theme sources used by the theme manager.

## Location

`src/main/java/com/duckos/enums/ThemeMode.java`

## Dependencies

- No explicit imports; the type relies only on `java.lang` (`Enum`).

## Fields and constants

- `SYSTEM` — use the operating system's inferred light/dark preference with the built-in palette.
- `SYSTEM_PALETTE` — derive the full palette from the running desktop environment (Noctalia, Stylix/Xresources) with a built-in fallback.
- `LIGHT` — force the built-in light palette.
- `DARK` — force the built-in dark palette.

## API and hooks

- Standard enum API inherited from `Enum`: `values()`, `valueOf(String)`, `name()`, and `ordinal()`.
- No custom methods, constructors, properties, or hooks.

## How it works

`ThemeMode` is a plain four-constant enum annotated in source as the user-selectable theme source. Its declaration order is significant: `ThemeManager.cycle()` advances with `(getMode().ordinal() + 1) % values().length`, so cycling produces `SYSTEM → SYSTEM_PALETTE → LIGHT → DARK → SYSTEM`. `ThemeManager.updateLabel()` switches on the same constants to produce the displayed source names `System`, `System Colors`, `Light`, and `Dark`, and adds mode-specific suffixes only for the two system modes. `ThemeManager.apply()` also branches on these values: `SYSTEM` uses the cached `detectedTheme`, `SYSTEM_PALETTE` uses the cached `SystemPalette.Snapshot`, and `LIGHT`/`DARK` lower-case the enum name to select a built-in palette by key. Detection and snapshot loading happen in `refreshSystemState()` off the JavaFX thread.

## Inputs and outputs

- Inputs: none; the enum has no runtime inputs.
- Outputs: the mode values consumed by `ThemeManager` for palette selection, cycling order, and label text.

## Events, state, and threading

The enum is immutable and stateless. Instances are held in `ThemeManager.mode`, a JavaFX `ObjectProperty`, so changing the mode fires that property's listeners. No listeners or threads are defined here.

## Invariants and edge cases

- The order of constants defines the UI cycle order; reordering them changes `ThemeManager.cycle()` behavior.
- Adding a constant without updating the `switch` expressions in `ThemeManager.updateLabel()` would fail compilation.
- `ThemeManager.setMode(null)` coerces the value to `SYSTEM`, so a null mode never reaches this type's consumers.

## Related files

- `src/main/java/com/duckos/theme/ThemeManager.java` — owns the mode property, cycles these values, and maps them to palettes and labels.
- `src/main/java/com/duckos/controllers/MainController.java` — theme button calls `ThemeManager.cycle()`.

## Verification

- `ThemeCheck`.
