# ThemeManager

> Singleton theme service that resolves built-in or system-derived palettes, generates a JavaFX stylesheet, and publishes theme colors and label text.

## Location
`src/main/java/com/duckos/theme/ThemeManager.java`

## Dependencies
- `java.io.IOException`, `java.io.InputStream`, `java.nio.charset.StandardCharsets` — resource and file I/O.
- `java.nio.file.Files`, `java.nio.file.Path` — temporary stylesheet creation and writes.
- `java.util.Locale`, `java.util.Map` — key normalization and palette maps.
- `java.util.concurrent.TimeUnit` — timeout for external commands.
- `java.util.regex.Matcher`, `java.util.regex.Pattern` — CSS placeholder substitution.
- `com.fasterxml.jackson.core.type.TypeReference`, `com.fasterxml.jackson.databind.ObjectMapper` — parse `themes.json` into nested maps.
- `com.duckos.theme.palette.SystemPalette` — system palette snapshot provider.
- `javafx.application.Platform` — marshal background watcher changes onto the UI thread.
- `javafx.beans.property.ObjectProperty`, `SimpleObjectProperty`, `SimpleStringProperty`, `StringProperty` — observable mode, resolved theme, and label.
- `javafx.scene.Scene`, `javafx.scene.paint.Color` — stylesheet attachment and color conversion.

## Fields and constants
- `INSTANCE` — the eager singleton instance.
- `PLACEHOLDER` — regex `\{\{\s*([a-z0-9-]+)\s*\}\}` matching CSS template tokens such as `{{ primary }}`.
- `PALETTE_RESOURCE` — `"/com/duckos/css/themes.json"`, the built-in palette resource.
- `TEMPLATE_RESOURCE` — `"/com/duckos/css/theme-template.css"`, the CSS template resource.
- `mapper` — `ObjectMapper` used to deserialize palettes.
- `mode` — `ObjectProperty<ThemeMode>`, default `ThemeMode.SYSTEM`; changing it triggers `apply()`.
- `resolvedTheme` — `ObjectProperty<String>`, default `"dark"`; changing it triggers `updateLabel()`.
- `label` — `StringProperty`, initially `"Theme: System"`, rewritten to the `◐  Theme: ...` form during construction.
- `palettes` — `Map<String, Map<String, String>>` of built-in palettes keyed by theme name; starts as `Map.of()`.
- `systemPalette` — `volatile SystemPalette.Snapshot` holding the most recently resolved system palette, or null for non-system-palette modes.
- `template` — final CSS template string loaded once.
- `scene` — the attached JavaFX `Scene`; no stylesheet is written until this is non-null.
- `stylesheet` — lazily created temporary `.css` file reused for all subsequent writes.
- `watcherStarted` — guard so the system watcher thread is started only once.

## API and hooks
- `public static ThemeManager getInstance()` — returns the singleton.
- `public void attachScene(Scene scene)` — stores the scene, applies the current theme, and starts the system watcher.
- `public ThemeMode getMode()`, `public void setMode(ThemeMode value)`, `public ObjectProperty<ThemeMode> modeProperty()` — mode access; `setMode` maps null to `SYSTEM`.
- `public ObjectProperty<String> resolvedThemeProperty()`, `public String getResolvedTheme()` — resolved theme name access.
- `public StringProperty labelProperty()`, `public String getLabel()` — display label access.
- `public void cycle()` — advances to the next `ThemeMode` using enum ordinal modulo the number of values.
- `public String color(String key)` — resolves a semantic palette key; null keys normalize to `"outline"`.
- `public Color paint(String key)` — `Color.web(color(key))` for canvas/inline code.
- Constructor hooks: `mode` listener calls `apply()`; `resolvedTheme` listener calls `updateLabel()`; `updateLabel()` is also called once at construction.
- Private implementation methods: `apply()`, `generatedCss()`, `activePalette()`, `updateLabel()`, `capitalize(String)`, `loadPalettes()`, `loadTemplate()`, `detectSystemTheme()`, `startSystemWatcher()`, and helpers `isThemeName`, `mentionsDark`, `mentionsLight`, `env`, `command`, `readSmallFile`, `fileContains`.

## How it works
The constructor loads the built-in palettes from `/com/duckos/css/themes.json` through Jackson into a `Map<String, Map<String, String>>`, and loads `/com/duckos/css/theme-template.css` as a UTF-8 string. Missing or unreadable resources are reported as `IllegalStateException`. It then installs the two property listeners and initializes the label.

Mode switching is driven by `setMode` and `cycle`. `setMode` replaces null with `SYSTEM`, and `cycle` steps through `ThemeMode.values()` in declaration order, giving `System → System Colors → Light → Dark → System`. Because `mode` is observable, every change calls `apply()`.

`apply()` resolves the current theme name. For `SYSTEM_PALETTE` it calls `SystemPalette.load(detectSystemTheme(), palettes)` and uses the returned snapshot's `theme()` as the detected name; for other modes it clears `systemPalette` and uses either `detectSystemTheme()` (`SYSTEM`) or the lower-cased enum name (`LIGHT`/`DARK`). It sets `resolvedTheme`, which fires the label listener, and calls `updateLabel()` directly as well. If no scene is attached, `apply()` stops there, so `color()`/`paint()` still work before UI startup. With a scene, it lazily creates a temp file named `duckos-theme-*.css` (marked `deleteOnExit`), writes the generated CSS in UTF-8, and replaces the scene's stylesheets with that file URI via `setAll`. Any `IOException` becomes an `IllegalStateException`.

CSS generation walks the template with the `PLACEHOLDER` pattern. For each `{{ key }}` token it looks up `palette.getOrDefault(key, palette.get("outline"))`, applies `Matcher.quoteReplacement`, and substitutes an empty string if even the outline fallback is missing. `activePalette()` selects the snapshot palette in `SYSTEM_PALETTE` mode, otherwise the built-in palette named by `resolvedTheme`, falling back to `"dark"` and finally throwing if no palettes were loaded.

System palette detection is heuristic because JavaFX 21 has no public color-scheme API. `detectSystemTheme()` checks, in order: `DUCKOS_THEME` if it contains dark/light; `GTK_THEME` substrings; the `apple.awt.Application.Appearance` system property; `gsettings get org.gnome.desktop.interface color-scheme`; `gsettings get org.gnome.desktop.interface gtk-theme`; `~/.config/gtk-3.0/settings.ini` and `gtk-4.0/settings.ini` for `prefer-dark-theme=true`; dark/light mentions in `gtk-3.0/settings.ini` and `kdeglobals`; and finally defaults to `"dark"`. The `command` helper runs external programs with a one-second timeout via `ProcessBuilder`, forcibly destroys them on timeout, and returns null on I/O failure or interruption (restoring the interrupt flag). File helpers swallow I/O errors.

Scene attachment also starts a daemon thread named `duckos-system-theme-watcher`, guarded by `watcherStarted`. It sleeps 20 seconds per cycle. In `SYSTEM` mode it compares `detectSystemTheme()` with `resolvedTheme`; in `SYSTEM_PALETTE` mode it reloads a snapshot and compares palette, source, and theme. Any difference triggers `Platform.runLater(this::apply)` so stylesheet changes happen on the JavaFX thread.

Label text is produced by `updateLabel()`: `"◐  Theme: " + source + suffix`. `source` is `System`, `System Colors`, `Light`, or `Dark`. `SYSTEM` adds `" (" + capitalize(resolvedTheme) + ")"`; `SYSTEM_PALETTE` adds `" (" + snapshot.source() + " · " + capitalize(snapshot.theme()) + ")"` when a snapshot exists, otherwise no suffix; `LIGHT` and `DARK` add no suffix. `capitalize` upper-cases the first character only.

## Inputs and outputs
- Inputs: `ThemeMode` changes from the UI, the two classpath resources, environment variables, system properties, GNOME settings, config files, and the attached `Scene`.
- Outputs: a generated temporary CSS file applied to the scene, `resolvedTheme` and `label` property values, and palette colors returned by `color`/`paint`.

## Events, state, and threading
`mode` and `resolvedTheme` are JavaFX properties with listeners; `label` is bound by consumers such as `MainController`. `attachScene` starts one daemon watcher thread that periodically performs detection off the UI thread and marshals changes with `Platform.runLater`. External commands are bounded by one-second waits. The stylesheet is written on whichever thread calls `apply()` (UI thread for listeners and `runLater`). There is no explicit disposal: the watcher runs until the JVM exits, and the temporary file relies on `deleteOnExit`.

## Invariants and edge cases
- Singleton construction means resources are loaded exactly once.
- At least a `"dark"` built-in palette must exist or palette lookup throws.
- `setMode(null)` is normalized to `SYSTEM`; `color(null)` resolves `"outline"`, and a missing key also falls back to `"outline"`.
- Unknown CSS placeholders resolve to `"outline"` or to an empty string when no outline exists.
- No stylesheet file is created before a scene is attached.
- The watcher is started at most once, and in `SYSTEM_PALETTE` mode compares all three snapshot components.
- Detection failures degrade to null values or the `"dark"` default rather than throwing.

## Related files
- `src/main/java/com/duckos/enums/ThemeMode.java` — the modes cycled and switched on here.
- `src/main/java/com/duckos/theme/palette/SystemPalette.java` — supplies the `SYSTEM_PALETTE` snapshot.
- `src/main/resources/com/duckos/css/themes.json` — built-in palette map.
- `src/main/resources/com/duckos/css/theme-template.css` — template containing `{{ key }}` placeholders.
- `src/main/java/com/duckos/App.java` — calls `attachScene` before showing the stage.
- `src/main/java/com/duckos/controllers/MainController.java` — binds the theme button to `labelProperty` and calls `cycle()`.

## Verification
- `ThemeCheck`.
