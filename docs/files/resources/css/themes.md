# themes.json

> Static dark and light palette definitions used to fill the placeholders in `theme-template.css`.

## Location

`src/main/resources/com/duckos/css/themes.json`

## Dependencies

- `src/main/resources/com/duckos/css/theme-template.css` — every token key here corresponds to a `{{token}}` placeholder there.
- `com.duckos.theme.ThemeManager` — selects a palette and drives substitution/style installation.
- `com.duckos.enums.ThemeMode` — enumerates the theme modes exposed by the UI.
- `com.duckos.theme.palette.PaletteAssembler`, `PaletteSources`, `SystemPalette` — assemble and resolve palette values, including the system-derived role.

## Structure

The JSON is a single object with exactly two top-level keys, `dark` and `light`. Each value is a flat map from palette-token name to a CSS color string. Values are either six-digit hex colors (for example `#0f131d`), `rgba(...)` overlays, or the literal `transparent`. There is no nested schema, metadata, or version field.

## Contents and behavior

Both palettes define the same key set, grouped by role:

- Surfaces: `background`, `surface`, `surface-low`, `surface-high`, `surface-highest`, `surface-lowest`, `surface-bright`.
- Foregrounds: `on-surface`, `on-surface-variant`, `outline`, `outline-variant`.
- Primary family: `primary`, `primary-container`, `primary-hover`, `on-primary`, `on-primary-container`, plus overlays `primary-soft` and `primary-border`.
- Secondary: `secondary`, `on-secondary`.
- Tertiary family: `tertiary`, `tertiary-container`, `tertiary-hover`, `on-tertiary`, plus `tertiary-soft`.
- Error family: `error`, `error-hover`, `on-error`, plus `error-soft` and `error-border`.
- Shadows: `shadow`, `shadow-strong`, `shadow-medium`, `shadow-soft`.
- Gantt colors: `gantt-primary`, `gantt-tertiary`, `gantt-secondary`, `gantt-error`, `gantt-surface`; the FUTURE padding block uses the existing `background` color.
- Queue visualization: `ring-empty`.
- Utility: `transparent`.

The dark palette uses a deep navy/charcoal base with cyan primary and warm tertiary accents; the light palette uses a near-white base with teal primary and amber tertiary accents and correspondingly darker foregrounds. Alpha values on the soft, border, shadow, Gantt, and ring tokens let overlays work over both bases.

There is no `system` object in this file. The `System` theme label shown in the shell is handled by the theme subsystem: `SystemPalette` and related classes resolve the system palette role at runtime, and `PaletteAssembler` merges those values with the static map before substitution. This JSON is the static source for the explicit dark and light palettes only.

## Inputs and outputs

- Inputs: file contents parsed as JSON by the theme subsystem; a selected palette name (`dark` or `light`) or a system-derived palette role.
- Outputs: a token-to-color map used to replace `{{token}}` placeholders in `theme-template.css`.

## Integration points

- `src/main/resources/com/duckos/css/theme-template.css` — consumer of every palette key.
- `src/main/java/com/duckos/theme/ThemeManager.java` — reads the palettes and applies theme changes.
- `src/main/java/com/duckos/theme/palette/PaletteAssembler.java` — combines static and system palette values.
- `src/main/java/com/duckos/theme/palette/SystemPalette.java` — supplies the system-palette role.
- `src/main/resources/com/duckos/views/MainLayout.fxml` — displays the current theme through `themeBtn`.

## Invariants and edge cases

- `dark` and `light` must contain identical key sets, otherwise switching themes leaves a placeholder unresolved.
- Keys must match the placeholder names exactly, including hyphens.
- Removing or renaming a key requires updating `theme-template.css` and any palette assembly code.
- `transparent` is a literal CSS keyword, not a color value; consumers should not parse it numerically.
- System palette behavior is not encoded here; do not expect a `system` key to be added to this file.

## Related files

- `src/main/resources/com/duckos/css/theme-template.css` — stylesheet whose placeholders these values fill.
- `src/main/java/com/duckos/theme/palette/SystemPalette.java` — runtime source for the system role.
- `src/main/resources/com/duckos/views/MainLayout.fxml` — theme toggle surface.

## Verification

- `ThemeCheck`
- Maven build
