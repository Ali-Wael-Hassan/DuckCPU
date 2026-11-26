# PaletteAssembler

> Package-private utility that expands source color roles into the complete semantic palette consumed by the generated stylesheet.

## Location

`src/main/java/com/duckos/theme/palette/PaletteAssembler.java`

## Dependencies

- `java.util.HashMap`, `java.util.Map` — build the resolved palette map.
- `java.util.Locale` — locale-independent numeric formatting.
- `com.duckos.theme.palette.SystemPalette.Snapshot` — return type of `assemble`.

## Fields and constants

- No fields; the class is `final` with a private constructor and only static helpers.
- String keys used by `assemble` include the semantic tokens `background`, `surface`, `surface-low`, `surface-high`, `surface-highest`, `surface-lowest`, `surface-bright`, `on-surface`, `on-surface-variant`, `outline`, `outline-variant`, `primary`, `primary-container`, `primary-hover`, `on-primary`, `on-primary-container`, `secondary`, `on-secondary`, `tertiary`, `tertiary-container`, `tertiary-hover`, `on-tertiary`, `error`, `error-hover`, `on-error`, `shadow`, `shadow-strong`, `shadow-medium`, `shadow-soft`, `primary-soft`, `primary-border`, `tertiary-soft`, `error-soft`, `error-border`, `gantt-primary`, `gantt-tertiary`, `gantt-secondary`, `gantt-error`, `gantt-surface`, and `ring-empty`.

## API and hooks

- `static SystemPalette.Snapshot assemble(String source, String theme, Map<String, String> roles, Map<String, Map<String, String>> builtIns)` — resolves roles into a full palette; returns null when required inputs are missing.
- `static String role(Map<String, String> roles, String... names)` — returns the first non-blank trimmed value for the given aliases.
- `static String first(String... values)` — returns the first non-blank trimmed value.
- `static String resource(Map<String, String> resources, String key)` — convenience wrapper over `first` for map lookups.
- `static double luminance(String color)` — Rec. 709 relative luminance used to infer light/dark from a background color.
- Private helpers: `put(Map, String, String)` (skips null values), `parseRgb(String)`, `rgba(String, double)`, and `mix(String, String, double)`.

## How it works

`assemble` starts from the built-in palette for the requested theme, falling back to `"dark"`; if neither exists it returns null. It then reads source roles through `role`/`first`, which accept multiple aliases such as `background`/`mBackground`, `surface`/`mSurface`, `surface_container`/`mSurfaceContainer`/`mSurfaceVariant`/`mSurface`, and so on. Surface variants fall back through low/high/highest/lowest/bright chains; `onSurfaceVariant` falls back to `onSurface`; `hover` falls back to `primary`; `shadow` falls back to `background`. Ten roles are mandatory: `background`, `onSurface`, `primary`, `onPrimary`, `secondary`, `onSecondary`, `tertiary`, `onTertiary`, `error`, and `onError`. If any is missing, `assemble` returns null.

The mandatory and resolved values are copied over the built-in base into a `HashMap` via `put`, so every token in the stylesheet has a value. `outline` is set from `onSurfaceVariant`, while `outline-variant` uses `outline_variant`/`mOutlineVariant`/`mOutline` and then `outline`/`mOutline`. Several keys are direct aliases: `primary-container` equals `primary`, `on-primary-container` equals `onPrimary`, `tertiary-container` equals `tertiary`, and `primary-hover` equals the resolved `hover` value. Two hover colors are derived by `mix`: `tertiary-hover` blends tertiary with `onTertiary` at weight 0.12, and `error-hover` blends error with `onError` at 0.12. `mix` parses both colors, returns the original `from` value if either parse fails, blends each RGB channel linearly, and formats `#rrggbb` with `Locale.ROOT`.

The `rgba` helper underpins the translucent derived keys. `parseRgb` strips an optional leading `#`, expands three-digit hex to six digits, accepts six- or eight-digit input but uses only the first six hex digits (an existing alpha component is ignored), and parses with `Long.parseLong(..., 16)`. Invalid input yields null. `rgba` formats `rgba(r,g,b,a)` with two decimal places under `Locale.ROOT`, returning null when parsing fails; `put` then skips that key. Derived alpha tokens are: `shadow` 0.20, `shadow-strong` 0.30, `shadow-medium` 0.25, `shadow-soft` 0.18, `primary-soft` 0.12, `primary-border` 0.38, `tertiary-soft` 0.18, `error-soft` 0.16, `error-border` 0.34, `gantt-primary` 0.28, `gantt-tertiary` 0.28, `gantt-secondary` 0.26, `gantt-error` 0.32, `gantt-surface` 0.55 of `surfaceHigh`, and `ring-empty` 0.65 of `surfaceLow`.

`luminance` converts a color to `(0.2126*r + 0.7152*g + 0.0722*b) / 255`, returning 0 for unparseable colors; `PaletteSources.fromXresources` uses it to choose the light or dark base palette.

JSON loading is not performed inside this class. Upstream, `PaletteSources.readPaletteVariant` uses Jackson to read a JSON file into a `JsonNode` and `flatten` turns the selected variant into the `roles` map; `ThemeManager` loads the built-in `themes.json` into the `builtIns` map of maps. This assembler consumes those already-parsed maps. Likewise, placeholder replacement is a downstream step: `ThemeManager.generatedCss()` matches `{{ key }}` tokens in `theme-template.css` and substitutes values from the palette assembled here. `SystemPalette.Snapshot` copies the final map with `Map.copyOf`.

## Inputs and outputs

- Inputs: a source label, a theme name, a map of source roles with Material-style aliases, and the map of built-in palettes.
- Outputs: a `SystemPalette.Snapshot` containing the source, theme, and complete semantic palette, or null when prerequisites are missing.

## Events, state, and threading

This is a stateless, synchronous utility. Its methods may be invoked from the JavaFX thread during startup or from the daemon watcher thread through `SystemPalette.load`; the local `HashMap` and lack of static mutable state make it safe for either caller. It defines no listeners, properties, or lifecycle hooks.

## Invariants and edge cases

- A base palette (`theme` or `"dark"`) must exist before any roles are applied.
- All ten mandatory roles must be non-blank or assembly fails.
- Blank strings are treated as absent by `role` and `first`.
- Eight-digit hex colors are accepted but their alpha is discarded.
- Null derived values are never inserted into the palette.
- Locale-independent formatting keeps colors valid regardless of system locale.
- The returned snapshot's palette is immutable.

## Related files

- `src/main/java/com/duckos/theme/palette/SystemPalette.java` — calls `assemble` and wraps its result.
- `src/main/java/com/duckos/theme/palette/PaletteSources.java` — parses JSON/Xresources into the roles consumed here.
- `src/main/java/com/duckos/theme/ThemeManager.java` — performs template placeholder replacement with the assembled palette.
- `src/main/resources/com/duckos/css/theme-template.css` — declares the `{{ key }}` placeholders satisfied by these tokens.

## Verification

- `ThemeCheck`.
