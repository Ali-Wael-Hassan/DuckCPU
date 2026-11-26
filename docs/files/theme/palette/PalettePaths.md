# PalettePaths

> Package-private helper providing filesystem and environment lookups for Noctalia and Stylix palette sources.

## Location

`src/main/java/com/duckos/theme/palette/PalettePaths.java`

## Dependencies

- `java.nio.file.Files` — existence check for the Stylix palette file.
- `java.nio.file.Path` — path construction.
- `java.util.Locale` — case-insensitive matching.

## Fields and constants

- No fields or constants; the class is `final` with a private constructor and static methods only.
- Recognized environment names are string literals: `NOCTALIA_CONFIG_HOME`, `NOCTALIA_STATE_HOME`, `XDG_CONFIG_HOME`, `XDG_STATE_HOME`, `XDG_CONFIG_DIRS`.
- Recognized relative paths are `"noctalia"`, `".config"`, `".local/state"`, and `".config/stylix/palette.html"`.

## API and hooks

- `static Path noctaliaConfig()` — directory holding Noctalia configuration.
- `static Path noctaliaState()` — directory holding Noctalia state.
- `static Path home()` — user home directory.
- `static String env(String name)` — trimmed environment value or null when absent/blank.
- `static String envOr(String name, String fallback)` — environment value with a default.
- `static String trimToNull(String value)` — null/blank normalization for palette fields.
- `static String normalizeTheme(String value)` — maps any string containing `light` to `"light"`, everything else to `"dark"`.
- `static boolean isStylix()` — detects a Stylix installation.

## How it works

`noctaliaConfig()` honors `NOCTALIA_CONFIG_HOME` by returning `Path.of(override, "noctalia")`. Otherwise it uses `XDG_CONFIG_HOME` or `<user.home>/.config` as the base and appends `"noctalia"`. `noctaliaState()` follows the same pattern with `NOCTALIA_STATE_HOME`, `XDG_STATE_HOME`, or `<user.home>/.local/state`, again appending `"noctalia"`.

`home()` reads the `user.home` system property with `"."` as a fallback. `env` returns null for unset or blank variables and trims non-blank values; `envOr` substitutes a caller-provided fallback; `trimToNull` applies the same blank-to-null rule to arbitrary strings.

`normalizeTheme` performs a case-insensitive check for the substring `light` using `Locale.ROOT`; anything else, including null, becomes `"dark"`. This is the default used when a system source does not state a variant. `isStylix` returns true when `XDG_CONFIG_DIRS` contains `stylix` (case-insensitively) or when `<user.home>/.config/stylix/palette.html` exists; `PaletteSources.fromXresources` uses it to label an Xresources-derived palette as `Stylix` instead of `Xresources`.

## Inputs and outputs

- Inputs: environment variables, the `user.home` system property, and the filesystem.
- Outputs: resolved `Path` objects for Noctalia config/state and home, normalized strings, and the Stylix detection boolean.

## Events, state, and threading

The class is stateless and performs no caching. Calls are synchronous filesystem/environment reads with no JavaFX involvement, so they are safe from either the UI thread or the theme watcher thread. There are no listeners, properties, or lifecycle hooks.

## Invariants and edge cases

- Blank environment variables are treated as absent.
- XDG and home-relative defaults are applied when overrides are not set.
- An unrecognized or null theme name always normalizes to `"dark"`.
- `isStylix` requires either an XDG hint or the palette file; a missing file alone does not disable detection if `XDG_CONFIG_DIRS` mentions Stylix.
- No path existence is checked except the Stylix palette file; callers handle missing palette files themselves.

## Related files

- `src/main/java/com/duckos/theme/palette/PaletteSources.java` — uses these paths to locate settings and palette JSON files.
- `src/main/java/com/duckos/theme/palette/SystemPalette.java` — uses `noctaliaState()` to find `settings.toml`.

## Verification

- `ThemeCheck`.
