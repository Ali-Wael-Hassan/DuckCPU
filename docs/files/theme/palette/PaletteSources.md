# PaletteSources

> Package-private readers that turn Noctalia settings, generated wallpaper palettes, community/custom JSON, and Xresources into system palette snapshots.

## Location

`src/main/java/com/duckos/theme/palette/PaletteSources.java`

## Dependencies

- `java.io.IOException`, `java.nio.charset.StandardCharsets` — file and process output decoding.
- `java.nio.file.Files`, `java.nio.file.Path` — config and palette file access.
- `java.util.ArrayList`, `java.util.Iterator`, `java.util.LinkedHashMap`, `java.util.List`, `java.util.Map`, `java.util.Map.Entry` — ordered role collection and command construction.
- `java.util.concurrent.TimeUnit` — subprocess timeout.
- `com.fasterxml.jackson.databind.JsonNode`, `com.fasterxml.jackson.databind.ObjectMapper` — parse generated palette output and community/custom JSON.
- `com.duckos.theme.palette.PaletteAssembler`, `PalettePaths`, `SystemPalette.Snapshot` — role resolution and result type.

## Fields and constants

- `MAPPER` — static `ObjectMapper` used for all JSON parsing.
- No instance fields; the class is `final` with a private constructor.

## API and hooks

- `static SystemPalette.Snapshot fromNoctalia(Map<String, String> config, Path settings, String fallback, Map<String, Map<String, String>> builtIns)` — try wallpaper-derived, community, then custom palettes.
- `static SystemPalette.Snapshot fromXresources(Map<String, Map<String, String>> builtIns)` — read `~/.Xresources` and map terminal colors to semantic roles.
- `static Map<String, String> readTomlSection(Path path, String section)` — extract key/value pairs from one TOML section.
- Private helpers: `generateFromWallpaper(String image, String scheme)`, `readPaletteVariant(Path path, String theme)`, and `flatten(JsonNode root, String theme)`.

## How it works

`fromNoctalia` normalizes the theme from `config.getOrDefault("mode", fallback)` and reads the optional `source`. When `source` equals `wallpaper`, it reads the `wallpaper.default` TOML section and falls back to `wallpaper.last`; if a `path` exists, it invokes `generateFromWallpaper`. That helper runs `noctalia theme <image> [--scheme <scheme>] --both` through `ProcessBuilder` with merged error stream and a three-second timeout, forcibly destroying the process on timeout. On exit code 0 it parses stdout as a JSON tree. `flatten` selects the requested theme variant, then `"dark"`, then the root object, and collects non-blank value nodes into a role map. A successful result is assembled with source label `Noctalia`.

If wallpaper generation yields no roles, `community_palette` is tried from `<noctaliaState()>/community-palettes/<name>.json`, and then `custom_palette` from `<noctaliaConfig()>/palettes/<name>.json`. Both use `readPaletteVariant` (regular-file check, UTF-8 read, Jackson parse, `flatten`) and assemble snapshots labeled `Noctalia <community>` or `Noctalia <custom>`. If none of the three paths succeeds, `fromNoctalia` returns null.

`fromXresources` reads `<user.home>/.Xresources` line by line, skipping lines without a colon and lines whose trimmed form starts with `!`. It strips leading `*` and `.` characters from keys and stores non-empty key/value pairs in a `LinkedHashMap`. It requires `background` or `color0`; otherwise it returns null. The theme is chosen from `PaletteAssembler.luminance(background) >= 0.5 ? "light" : "dark"`. It builds roles by mapping: `background`/`color0` to background and surfaces; `color18`, `color19`, `color20`, `color7` to surface container variants; `foreground`/`color7` to on-surface and variant; `color8`/`color7` to `outline_variant`; `color12`/`color4` to primary, `color13`/`color5` to secondary, `color14`/`color6` to tertiary, and `color1`/`color9` to error; `background` as the matching `on-*` color; `color20`/`color12` as `hover`; and background as `shadow`. The snapshot is labeled `Stylix` when `PalettePaths.isStylix()` is true, otherwise `Xresources`.

`readTomlSection` returns an empty map when the path is missing or not a regular file. It tracks the current `[section]` name, ignores lines outside the requested section, skips blanks and `#` comments, splits on the first `=`, and removes a matching pair of single or double quotes from values. I/O errors leave a partial (possibly empty) map so another palette source can be tried.

## Inputs and outputs

- Inputs: Noctalia config map and `settings.toml` path, filesystem palette JSON, `~/.Xresources`, environment-derived paths from `PalettePaths`, and the built-in palette map.
- Outputs: a `SystemPalette.Snapshot` with source, theme, and roles, or null when no source yields a valid palette.

## Events, state, and threading

No JavaFX types are used. Parsing and subprocess calls are synchronous; `SystemPalette.load` now calls these methods only from `ThemeManager.refreshSystemState()` on the single-thread refresh executor or daemon watcher, never from the JavaFX application thread. The static `ObjectMapper` is used by that serialized work. External commands are bounded by one- and three-second timeouts; interrupts restore the thread's interrupt flag. There are no listeners or lifecycle hooks.

## Invariants and edge cases

- Source preference is wallpaper → community → custom → null for Noctalia, then Xresources as a separate fallback in `SystemPalette`.
- Missing, unreadable, or unparseable sources degrade to null rather than throwing.
- `flatten` requires an object node and returns null when no non-blank value fields exist.
- `readTomlSection` ignores inline TOML complexity and only handles simple `key = value` pairs with optional surrounding quotes.
- Xresources parsing requires a background color and otherwise yields null; luminance decides light/dark.
- Process timeouts forcibly destroy child processes and return null.

## Related files

- `src/main/java/com/duckos/theme/palette/SystemPalette.java` — orchestrates these readers and falls back to built-ins.
- `src/main/java/com/duckos/theme/palette/PaletteAssembler.java` — converts parsed roles into the full palette.
- `src/main/java/com/duckos/theme/palette/PalettePaths.java` — resolves Noctalia and Stylix locations.
- `src/main/java/com/duckos/theme/ThemeManager.java` — calls `SystemPalette.load` from background refresh jobs only.

## Verification

- `ThemeCheck`.
