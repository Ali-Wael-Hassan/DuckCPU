# ThemeManager

> Singleton theme service that resolves built-in or system-derived palettes, generates a JavaFX stylesheet, and publishes theme colors and label text.

## Location

`src/main/java/com/duckos/theme/ThemeManager.java`

## Dependencies

- `java.io.IOException`, `java.io.InputStream`, `java.nio.charset.StandardCharsets` — resource and file I/O.
- `java.nio.file.Files`, `java.nio.file.Path` — temporary stylesheet creation and writes.
- `java.util.Locale`, `java.util.Map`, `java.util.Objects` — key normalization, palette maps, and snapshot comparison.
- `java.util.concurrent.ExecutorService`, `Executors`, `TimeUnit` — single background refresh thread and external command timeout.
- `java.util.concurrent.atomic.AtomicBoolean` — coalescing queued stylesheet applications.
- `java.util.regex.Matcher`, `java.util.regex.Pattern` — CSS placeholder substitution.
- `com.fasterxml.jackson.core.type.TypeReference`, `com.fasterxml.jackson.databind.ObjectMapper` — parse `themes.json` into nested maps.
- `com.duckos.theme.palette.SystemPalette` — system palette snapshot provider.
- `javafx.application.Platform` — marshal background refresh results onto the UI thread.
- `javafx.beans.property.ObjectProperty`, `SimpleObjectProperty`, `SimpleStringProperty`, `StringProperty` — observable mode, resolved theme, and label.
- `javafx.scene.Scene`, `javafx.scene.paint.Color` — stylesheet attachment and color conversion.

## Fields and constants

- `INSTANCE` — the eager singleton instance.
- `PLACEHOLDER` — regex `\{\{\s*([a-z0-9-]+)\s*\}\}` matching CSS template tokens such as `{{ primary }}`.
- `PALETTE_RESOURCE` — `"/com/duckos/css/themes.json"`, the built-in palette resource.
- `TEMPLATE_RESOURCE` — `"/com/duckos/css/theme-template.css"`, the CSS template resource.
- `mapper` — `ObjectMapper` used to deserialize palettes.
- `mode` — `ObjectProperty<ThemeMode>`, default `ThemeMode.SYSTEM`; its listener applies cached theme data and schedules background refresh for system modes.
- `resolvedTheme` — `ObjectProperty<String>`, default `"dark"`; changing it triggers `updateLabel()`.
- `label` — `StringProperty`, initially `"Theme: System"`, rewritten to the `◐  Theme: ...` form during construction.
- `refreshExecutor` — single daemon thread named `duckos-theme-refresh` for desktop detection and palette loading.
- `applyQueued` — `AtomicBoolean` that coalesces queued FX stylesheet applications.
- `currentMode` — volatile mirror of `mode` for reads from the refresh thread.
- `detectedTheme` — volatile cached result of `detectSystemTheme()`.
- `systemPalette` — volatile snapshot holding the most recently published system palette, or null for non-system-palette modes.
- `palettes` — `Map<String, Map<String, String>>` of built-in palettes keyed by theme name; starts as `Map.of()`.
- `template` — final CSS template string loaded once.
- `scene` — the attached JavaFX `Scene`; no stylesheet is written until this is non-null.
- `stylesheet` — lazily created temporary `.css` file reused for all subsequent writes.
- `lastCss` — last generated CSS text; identical text skips both the file rewrite and `setAll`.
- `watcherStarted` — guard so the system watcher thread is started only once.

## API and hooks

- `public static ThemeManager getInstance()` — returns the singleton.
- `public void attachScene(Scene scene)` — stores the scene, applies cached theme data, starts the system watcher, and schedules a background refresh.
- `public ThemeMode getMode()` — reads the volatile `currentMode` mirror.
- `public void setMode(ThemeMode value)` — writes `currentMode` before `mode.set`, so listeners observe the new mode; null maps to `SYSTEM`.
- `public ObjectProperty<ThemeMode> modeProperty()` — exposes the observable mode.
- `public ObjectProperty<String> resolvedThemeProperty()`, `public String getResolvedTheme()` — resolved theme name access.
- `public StringProperty labelProperty()`, `public String getLabel()` — display label access.
- `public void cycle()` — advances to the next `ThemeMode` using enum ordinal modulo the number of values.
- `public String color(String key)` — resolves a semantic palette key; null keys normalize to `"outline"`.
- `public Color paint(String key)` — `Color.web(color(key))` for canvas/inline code.
- Constructor hooks: the `mode` listener calls `apply()` immediately and schedules refresh for `SYSTEM`/`SYSTEM_PALETTE`; the `resolvedTheme` listener calls `updateLabel()`; `updateLabel()` is also called once at construction.
- Private implementation methods: `apply()`, `scheduleRefresh()`, `refreshSystemState()`, `queueApply()`, `generatedCss()`, `activePalette()`, `updateLabel()`, `capitalize(String)`, `loadPalettes()`, `loadTemplate()`, `detectSystemTheme()`, `startSystemWatcher()`, and helpers `isThemeName`, `mentionsDark`, `mentionsLight`, `env`, `command`, `readSmallFile`, `fileContains`.

## How it works

The constructor loads the built-in palettes from `/com/duckos/css/themes.json` through Jackson into a `Map<String, Map<String, String>>`, and loads `/com/duckos/css/theme-template.css` as a UTF-8 string. Missing or unreadable resources are reported as `IllegalStateException`. It then installs the two property listeners and initializes the label.

Mode switching is driven by `setMode` and `cycle`. `setMode` normalizes null to `SYSTEM`, publishes `currentMode`, then sets the observable `mode` property. The listener calls `apply()` with already cached data and schedules a background refresh when the new mode is `SYSTEM` or `SYSTEM_PALETTE`. `cycle` steps through `ThemeMode.values()` in declaration order, giving `System → System Colors → Light → Dark → System`.

`apply()` never runs desktop detection or palette loading. For `SYSTEM_PALETTE` it uses `systemPalette.theme()` when a snapshot exists; for `SYSTEM` it uses cached `detectedTheme`, falling back to `"dark"`; for `LIGHT`/`DARK` it uses the lower-cased enum name. It sets `resolvedTheme`, which fires the label listener, and calls `updateLabel()` directly as well. If no scene is attached, `apply()` stops there, so `color()`/`paint()` still work before UI startup. With a scene, it generates the CSS text and returns without touching the stylesheet when the text equals `lastCss` and the temp file still exists. Otherwise it lazily creates a temp file named `duckos-theme-*.css` (marked `deleteOnExit`), writes the generated CSS in UTF-8, replaces the scene's stylesheets with that file URI via `setAll`, and records `lastCss`. Any `IOException` becomes an `IllegalStateException`.

CSS generation walks the template with the `PLACEHOLDER` pattern. For each `{{ key }}` token it looks up `palette.getOrDefault(key, palette.get("outline"))`, applies `Matcher.quoteReplacement`, and substitutes an empty string if even the outline fallback is missing. `activePalette()` selects the snapshot palette in `SYSTEM_PALETTE` mode, otherwise the built-in palette named by `resolvedTheme`, falling back to `"dark"` and finally throwing if no palettes were loaded.

System palette detection is heuristic because JavaFX 21 has no public color-scheme API. `detectSystemTheme()` checks, in order: `DUCKOS_THEME` if it contains dark/light; `GTK_THEME` substrings; the `apple.awt.Application.Appearance` system property; `gsettings get org.gnome.desktop.interface color-scheme`; `gsettings get org.gnome.desktop.interface gtk-theme`; `~/.config/gtk-3.0/settings.ini` and `gtk-4.0/settings.ini` for `prefer-dark-theme=true`; dark/light mentions in `gtk-3.0/settings.ini` and `kdeglobals`; and finally defaults to `"dark"`. The `command` helper runs external programs with a one-second timeout via `ProcessBuilder`, forcibly destroys them on timeout, and returns null on I/O failure or interruption (restoring the interrupt flag). File helpers swallow I/O errors. This work now runs only on the refresh executor or the watcher thread, never inside `apply()`.

Scene attachment starts a daemon thread named `duckos-system-theme-watcher`, guarded by `watcherStarted`, and schedules `scheduleRefresh()`. `scheduleRefresh()` submits `refreshSystemState()` to the single-thread `refreshExecutor`. That synchronized method calls `detectSystemTheme()` and, in `SYSTEM_PALETTE` mode, `SystemPalette.load(...)`, compares the result with cached fields, publishes `detectedTheme` and `systemPalette`, and calls `queueApply()` only when something changed and a scene exists. `queueApply()` uses `AtomicBoolean.compareAndSet` so multiple refresh requests collapse into one `Platform.runLater(this::apply)`. The watcher sleeps 20 seconds per cycle and calls `refreshSystemState()` in both `SYSTEM` and `SYSTEM_PALETTE` modes.

Label text is produced by `updateLabel()`: `"◐  Theme: " + source + suffix`. `source` is `System`, `System Colors`, `Light`, or `Dark`. `SYSTEM` adds `" (" + capitalize(resolvedTheme) + ")"`; `SYSTEM_PALETTE` adds `" (" + snapshot.source() + " · " + capitalize(snapshot.theme()) + ")"` when a snapshot exists, otherwise no suffix; `LIGHT` and `DARK` add no suffix. `capitalize` upper-cases the first character only.

## Inputs and outputs

- Inputs: `ThemeMode` changes from the UI, the two classpath resources, environment variables, system properties, GNOME settings, config files, and the attached `Scene`.
- Outputs: a generated temporary CSS file applied to the scene, `resolvedTheme` and `label` property values, and palette colors returned by `color`/`paint`.

## Events, state, and threading

`mode`, `resolvedTheme`, and `label` are JavaFX properties with listeners. `currentMode`, `detectedTheme`, and `systemPalette` are volatile so the background refresh thread can read and publish them without touching JavaFX property state. `refreshSystemState()` is synchronized and serialized on one daemon executor. Expensive detection and subprocess work stay off the FX thread. `queueApply()` coalesces stylesheet mutations onto the FX thread, and `apply()` skips stylesheet replacement when the generated CSS is unchanged. There is no explicit disposal: the watcher and refresh threads are daemon threads, and the temporary file relies on `deleteOnExit`.

## Invariants and edge cases

- Singleton construction means resources are loaded exactly once.
- At least a `"dark"` built-in palette must exist or palette lookup throws.
- `setMode(null)` is normalized to `SYSTEM`; `color(null)` resolves `"outline"`, and a missing key also falls back to `"outline"`.
- Unknown CSS placeholders resolve to `"outline"` or to an empty string when no outline exists.
- No stylesheet file is created before a scene is attached.
- `apply()` never runs external commands or palette loading; detection failures degrade to null values or the `"dark"` default rather than throwing.
- Unchanged generated CSS does not rewrite the temp file or replace the scene stylesheet.
- Background refresh publishes only changed snapshots and coalesces apply requests, so stylesheet swaps cannot overlap.
- The watcher is started at most once.

## Related files

- `src/main/java/com/duckos/enums/ThemeMode.java` — the modes cycled and switched on here.
- `src/main/java/com/duckos/theme/palette/SystemPalette.java` — supplies the `SYSTEM_PALETTE` snapshot.
- `src/main/resources/com/duckos/css/themes.json` — built-in palette map.
- `src/main/resources/com/duckos/css/theme-template.css` — template containing `{{ key }}` placeholders.
- `src/main/java/com/duckos/App.java` — calls `attachScene` before showing the stage.
- `src/main/java/com/duckos/controllers/MainController.java` — binds the theme button to `labelProperty` and calls `cycle()`.

## Verification

- `ThemeCheck`.
