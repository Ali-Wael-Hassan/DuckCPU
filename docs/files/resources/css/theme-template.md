# theme-template.css

> JavaFX stylesheet template whose `{{token}}` placeholders are substituted with palette values at runtime.

## Location

`src/main/resources/com/duckos/css/theme-template.css`

## Dependencies

- `src/main/resources/com/duckos/css/themes.json` — supplies the `dark` and `light` token values substituted into placeholders.
- `com.duckos.theme.ThemeManager` — loads the template, applies substitutions, and installs the resulting stylesheet.
- `com.duckos.theme.palette.PaletteAssembler`, `PaletteSources`, `SystemPalette` — assemble the token map, including any system-derived palette values.
- All FXML views — reference the `styleClass` names defined here.

## Structure

The file is a flat sequence of JavaFX CSS rule sets, grouped by concern:

- Global/root and typography: `.app-root`, brand tokens, `.muted`, `.accent`, `.tertiary`, `.secondary`, `.error`, `.strong`, `.label-caps`, `.mono-small`, `.body-small`, `.headline`, `.headline-xl`, `.code-large`, `.chip-text`, `.avatar`.
- Shell and navigation: `.shell-top`, `.header`, `.navigation`, `.button` and its hover/active variants, `.active-nav`, `.sidebar`, `.section-label`, `.engine-footer`, `.engine-dot`, `.engine-version`, `.content-area`, `.page-scroll`, `.page`.
- Surfaces and selection states: `.surface`, `.surface-low`, `.panel`, `.inner-frame`, `.meta-tile`, `.tile`, `.segmented`, `.segment-selected`, `.segment-idle`, `.workload-selected`, `.workload-idle`, `.ghost-button`, `.primary-button`, `.wide-button`, `.accent-button`, `.icon-accent`, `.link-button`, `.preset-card`, `.preset-selected`, `.preset-idle`, `.parameter-card`, `.input-frame`, `.parameter-input`, `.table-action`.
- Transport, legend, and Gantt: `.clock-pill`, `.clock-display`, `.speed-input`, `.transport-idle`, `.transport-active`, `.transport-redo`, `.icon-button`, `.danger-hover`, `.play-icon`, `.transport-label`, `.legend*`, `.dot-*`, `.time-ruler`, `.gantt-container`, `.gantt-blocks`, `.gantt-block`, `.gantt-*`, `.gantt-label`, `.playhead`.
- Core/queue/heap panels: `.core-icon`, `.status-chip` and chip variants, `.queue-card`, `.queue-pid`, `.queue-badge`, `.queue-detail`, `.mini-progress`, `.policy-banner`, `.mode-strip`, `.ring-slot*`, `.heap-card*`, `.heap-role`, `.heap-pid`, `.heap-effective`, `.heap-meta`, `.dispatch-icon`, `.formula`.
- Metrics, tables, charts: `.metric-card`, `.metric-value`, `.data-table`, `.table-row-cell` states, `.table-view` header/filler/corner rules, `.table-column`, `.table-cell`, `.matrix-current`, `.chart-frame`.
- Text utilities: `.text-primary`, `.text-tertiary`, `.text-secondary`, `.text-error`, `.text-outline`.

## Contents and behavior

The header comment states that color values come from `themes.json` or the active system palette. Every color is written as a `{{palette-key}}` placeholder, for example `-fx-background-color: {{background}};`, `-fx-text-fill: {{on-surface}};`, and `dropshadow(gaussian, {{shadow-soft}}, 4, 0, 0, 1)`. There are no hardcoded color literals such as hex or `rgba(...)` values in the stylesheet; only font families, numeric sizes, radii, and opacities are literal. Font stacks use `Geist`, `Inter`, `Segoe UI`, `JetBrains Mono`, `Consolas`, `Space Grotesk`, `Segoe UI Symbol`, and `Noto Sans Symbols 2`.

Current Gantt rules are explicit:

- `.time-ruler .label` has `-fx-pref-width: 64px`, centered alignment, and variant-colored text; `.time-ruler .accent` emphasizes the current tick.
- Block spacing of 16px is handled in the renderer, not here: `.gantt-blocks` has `-fx-padding: 0`, and the FXML `ganttBlocks` `HBox` has `spacing="0"`.
- `.gantt-label` has `-fx-padding: 0 12px`, monospace typography, weight 700, and `{{on-surface}}` text.
- Block fills use palette placeholders `{{gantt-primary}}`, `{{gantt-tertiary}}`, `{{gantt-secondary}}`, `{{gantt-error}}`, `{{gantt-surface}}`, and `{{background}}`; `.gantt-block` adds radius 2 and opacity 0.85. The two-class rule `.gantt-block.gantt-background` gives FUTURE blocks the `{{background}}` fill and full opacity, so the generic block opacity cannot override them.
- `.gantt-container` uses `{{surface-lowest}}` with zero padding, and `.playhead` uses `{{primary}}` with a `{{primary-soft}}` glow.

Selection and state families use soft/border tokens such as `{{primary-soft}}`, `{{primary-border}}`, `{{tertiary-soft}}`, `{{error-soft}}`, `{{error-border}}`, `{{ring-empty}}`, and `{{transparent}}`, so the same template works for both dark and light palettes. Status chips combine those with `{{primary}}`, `{{error}}`, and `{{tertiary}}`. Table header and row states rely on `{{surface-high}}`, `{{surface}}`, `{{surface-low}}`, `{{outline-variant}}`, and `{{primary-soft}}`.

## Inputs and outputs

- Inputs: the raw template text plus a resolved palette map from `themes.json` or the system palette.
- Outputs: a concrete JavaFX stylesheet with all placeholders replaced, applied to the scene graph; a consistent visual language across shell, cockpit, config, and queue views.

## Integration points

- `src/main/resources/com/duckos/css/themes.json` — defines the values for every `{{token}}`.
- `src/main/java/com/duckos/theme/ThemeManager.java` — performs substitution and switches themes.
- `src/main/java/com/duckos/theme/palette/PaletteAssembler.java` — builds the full token map used for substitution.
- `src/main/java/com/duckos/theme/palette/SystemPalette.java` — provides system-derived palette role values.
- `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` — relies on the Gantt, transport, legend, and table rules.
- `src/main/resources/com/duckos/views/queues/QueueArchitecture.fxml` — relies on the ring, heap, and mode-strip rules.
- `src/main/resources/com/duckos/views/config/TestCaseConfig.fxml` — relies on preset and parameter-card rules.

## Invariants and edge cases

- Every `{{placeholder}}` must have a matching palette key; an unresolved placeholder yields an invalid CSS value.
- No color literal may be added directly, or that color will not respond to theme changes.
- The 16px Gantt gap is a renderer concern; changing CSS padding here does not control block spacing.
- The 64px ruler label width and 12px label padding are CSS-owned; renderer geometry should assume those values.
- Pseudo-class and hover rules must keep using placeholders so dark and light themes remain visually valid.

## Related files

- `src/main/resources/com/duckos/css/themes.json` — palette definitions consumed by this template.
- `src/main/resources/com/duckos/views/MainLayout.fxml` — root `app-root`/`shell-top`/`sidebar` consumers.
- `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` — primary Gantt and telemetry consumer.

## Verification

- `ThemeCheck`
- Maven build
