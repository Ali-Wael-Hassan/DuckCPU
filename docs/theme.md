# Theme pipeline

Theming converts palette data into one generated stylesheet attached to the
main JavaFX scene. Java sources use semantic color keys; hex and rgba literals
live in `themes.json` or are derived at runtime from system palette roles.

## Files

- [ThemeManager](files/theme/ThemeManager.md) — singleton service and generated CSS owner.
- [ThemeMode](files/enums/ThemeMode.md) — mode enum.
- [themes.json](files/resources/css/themes.md) — built-in dark and light palettes.
- [theme-template.css](files/resources/css/theme-template.md) — style sheet with `{{placeholder}}` tokens.
- [SystemPalette](files/theme/palette/SystemPalette.md) — source/theme/palette snapshot.
- [PaletteSources](files/theme/palette/PaletteSources.md) — reads system palette roles.
- [PalettePaths](files/theme/palette/PalettePaths.md) — resolves Noctalia and Stylix config locations.
- [PaletteAssembler](files/theme/palette/PaletteAssembler.md) — derives the semantic palette.

## Modes

`ThemeMode` values are, in cycle order:

1. `SYSTEM` — detect light or dark from OS/desktop settings; use the matching built-in palette.
2. `SYSTEM_PALETTE` — detect light or dark, then assemble a full palette from Noctalia/Stylix roles.
3. `LIGHT` — force the built-in light palette.
4. `DARK` — force the built-in dark palette.

`MainController.toggleTheme()` calls `ThemeManager.cycle()`, which advances the
mode with `(ordinal + 1) % values.length`.

## Loading

`ThemeManager` constructor loads:

- `/com/duckos/css/themes.json` with Jackson into `Map<String, Map<String, String>>`.
- `/com/duckos/css/theme-template.css` as UTF-8 text.

Missing resources throw `IllegalStateException`.

## Resolution

`apply()` decides the active palette from cached data:

- `SYSTEM`: cached `detectedTheme` returns `dark` or `light`; `activePalette()` uses `palettes.get(resolvedTheme)`.
- `LIGHT` / `DARK`: resolved theme is the lowercase mode name.
- `SYSTEM_PALETTE`: cached `systemPalette` supplies the assembled palette when available; otherwise the built-in `dark` palette is used.

Detection and `SystemPalette.load(...)` run in `refreshSystemState()` off the JavaFX thread, not inside `apply()`.

`activePalette()` falls back to the built-in `dark` palette if a resolved key is
missing. `color(key)` normalizes the key with lowercase, underscores to hyphens,
and falls back to `outline`. `paint(key)` calls `Color.web(color(key))`.

## System theme detection

`detectSystemTheme()` checks, in order:

1. `DUCKOS_THEME` environment variable if its value contains `dark` or `light`.
2. `GTK_THEME` environment variable.
3. `apple.awt.Application.Appearance` system property.
4. `gsettings get org.gnome.desktop.interface color-scheme`.
5. `gsettings get org.gnome.desktop.interface gtk-theme`.
6. `~/.config/gtk-3.0/settings.ini`, `~/.config/gtk-4.0/settings.ini`, and `~/.config/kdeglobals`.

`gsettings` runs with a one-second timeout through `ProcessBuilder`. Any
exception or timeout returns `null`. If nothing matches, detection defaults to
`dark`.

## System palette assembly

`SYSTEM_PALETTE` mode uses these steps:

1. `PalettePaths` resolves candidate Noctalia and Stylix files from config directories.
2. `PaletteSources` reads role names such as `background`, `surface`, `primary`, and `mPrimary` from those files.
3. `PaletteAssembler.assemble(source, theme, roles, builtIns)` starts from the matching built-in palette.
4. Required roles (`background`, `on-surface`, `primary`, `on-primary`, `secondary`, `on-secondary`, `tertiary`, `on-tertiary`, `error`, `on-error`) must all resolve, or assembly returns `null`.
5. Optional roles fill surface tiers, hover, shadow, and outline keys.
6. Derived keys are added:
   - `rgba(...)` values for shadows, soft colors, borders, Gantt block backgrounds, and empty ring slots.
   - `mix(tertiary, onTertiary, 0.12)` and `mix(error, onError, 0.12)`.
   - `luminance()` supports source palette selection.

`rgba()` parses `#rgb`, `#rrggbb`, or `#rrggbbaa` and emits
`rgba(r,g,b,alpha)` with `Locale.ROOT`. `mix()` interpolates the first three
channels and emits a lowercase hex color.

## CSS generation

`generatedCss()` scans the template with:

```text
\{\{\s*([a-z0-9-]+)\s*\}\}
```

Each placeholder is replaced with the active palette value for that key, or
`outline` as fallback, or an empty string if neither exists. `apply()` uses
cached `detectedTheme` / `systemPalette` data and never runs desktop detection.
It skips the write entirely when generated text equals `lastCss`. Otherwise it
writes the result to a temporary file created with prefix `duckos-theme-` and
suffix `.css`, marks it `deleteOnExit()`, and calls:

```java
scene.getStylesheets().setAll(stylesheet.toUri().toASCIIString());
```

Unchanged CSS therefore does not cause a stylesheet swap or black frame.

## Label and canvas colors

`updateLabel()` builds the button text:

```text
◐  Theme: <Source>[ (<detail>)]
```

Examples:

- `SYSTEM` → `◐  Theme: System (Dark)`
- `LIGHT` → `◐  Theme: Light`
- `SYSTEM_PALETTE` → `◐  Theme: System Colors (Noctalia · Dark)`

`MainController` binds `themeBtn.textProperty()` to this label.

Canvas code calls `ThemeManager.paint("PRIMARY")` and `paint("ERROR")` directly;
inline queue progress bars call `color(key)` to set `-fx-accent`.

## Watcher

`attachScene()` starts a daemon thread named `duckos-system-theme-watcher` once
and submits `scheduleRefresh()` to a single daemon `duckos-theme-refresh`
executor. The synchronized `refreshSystemState()` runs detection and, in
`SYSTEM_PALETTE` mode, `SystemPalette.load(...)`, off the JavaFX thread. Every
20 seconds the watcher calls that same method in `SYSTEM` and `SYSTEM_PALETTE`
modes.

`refreshSystemState()` publishes `detectedTheme` and `systemPalette` only when
they change, then calls `queueApply()`. That method uses an `AtomicBoolean` to
collapse multiple requests into one `Platform.runLater(this::apply)`, keeping
CSS mutation on the JavaFX application thread and preventing overlapping
stylesheet swaps.

## Gantt colors

Gantt blocks use style classes such as `gantt-primary`, `gantt-secondary`,
`gantt-tertiary`, `gantt-error`, `gantt-surface`, and `gantt-background`. Their
values come from palette keys `gantt-primary`, `gantt-secondary`,
`gantt-tertiary`, `gantt-error`, `gantt-surface`, and `background`, whether built
in or derived by `PaletteAssembler`. Java code passes only semantic color keys
to the renderer.

## Verification

Expected structural outputs:

```text
THEME_OK system=dark paletteLabel=◐  Theme: System Colors (Noctalia · Dark) palettePrimary=#c3c7cc paletteBackground=#131314
FXML_OK theme=dark label=◐  Theme: System Colors (Noctalia · Dark)
```
