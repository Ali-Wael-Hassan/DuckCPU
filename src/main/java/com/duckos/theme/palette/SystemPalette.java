package com.duckos.theme.palette;

import java.nio.file.Path;
import java.util.Map;

/**
 * Resolves the active desktop palette into the semantic tokens used by the
 * generated stylesheet.
 * Noctalia is preferred because it exposes the current wallpaper-derived
 * Material roles; Stylix and
 * other Xresources-based themes are used as the next source.
 */
public final class SystemPalette {

  private SystemPalette() {
  }

  /** A fully resolved palette plus the source it came from. */
  public record Snapshot(String source, String theme, Map<String, String> palette) {
    public Snapshot {
      palette = Map.copyOf(palette);
    }
  }

  /**
   * Load the system palette. Every snapshot is complete: built-in tokens fill any
   * role the system
   * source does not define, so the CSS template never sees an unresolved
   * placeholder.
   */
  public static Snapshot load(String fallbackTheme,
      Map<String, Map<String, String>> builtInPalettes) {
    String fallback = PalettePaths.normalizeTheme(fallbackTheme);
    Path settings = PalettePaths.noctaliaState().resolve("settings.toml");
    Map<String, String> noctaliaConfig = PaletteSources.readTomlSection(settings, "theme");
    if (!noctaliaConfig.isEmpty()) {
      Snapshot snapshot = PaletteSources.fromNoctalia(noctaliaConfig, settings, fallback,
          builtInPalettes);
      if (snapshot != null) {
        return snapshot;
      }
    }

    Snapshot stylix = PaletteSources.fromXresources(builtInPalettes);
    if (stylix != null) {
      return stylix;
    }

    Map<String, String> base = builtInPalettes.get(fallback);
    if (base == null) {
      base = builtInPalettes.get("dark");
    }
    if (base == null) {
      throw new IllegalStateException("No theme palettes were loaded");
    }
    return new Snapshot("Built-in", fallback, base);
  }
}
