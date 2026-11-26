package com.duckos.theme.palette;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

// Role: Resolves system theme configuration paths.

/** Filesystem and environment lookups for system palette sources. */
final class PalettePaths {

  // Role: Initialize PalettePaths.
  private PalettePaths() {
    // Stage 1: Prepare state.
  }

  // Role: Resolve the Noctalia config path.
  static Path noctaliaConfig() {
    // Stage 1: Prepare state.
    String override = env("NOCTALIA_CONFIG_HOME");
    if (override != null) {
      return Path.of(override, "noctalia");
    }
    return Path.of(envOr("XDG_CONFIG_HOME", home().resolve(".config").toString()), "noctalia");
  }

  // Role: Resolve the Noctalia state path.
  static Path noctaliaState() {
    // Stage 1: Prepare state.
    String override = env("NOCTALIA_STATE_HOME");
    if (override != null) {
      return Path.of(override, "noctalia");
    }
    return Path.of(envOr("XDG_STATE_HOME", home().resolve(".local").resolve("state").toString()),
        "noctalia");
  }

  // Role: Resolve the user home directory.
  static Path home() {
    // Stage 1: Prepare state.
    return Path.of(System.getProperty("user.home", "."));
  }

  // Role: Read an environment variable.
  static String env(String name) {
    // Stage 1: Prepare state.
    String value = System.getenv(name);
    return value == null || value.isBlank() ? null : value.trim();
  }

  // Role: Read an environment variable with a fallback.
  static String envOr(String name, String fallback) {
    // Stage 1: Prepare state.
    String value = env(name);
    return value == null ? fallback : value;
  }

  // Role: Trim text and return null when empty.
  static String trimToNull(String value) {
    // Stage 1: Prepare state.
    return value == null || value.isBlank() ? null : value.trim();
  }

  // Role: Normalize a theme name.
  static String normalizeTheme(String value) {
    // Stage 1: Prepare state.
    if (value != null && value.toLowerCase(Locale.ROOT).contains("light")) {
      return "light";
    }
    return "dark";
  }

  // Role: Detect a Stylix-managed desktop.
  static boolean isStylix() {
    // Stage 1: Read the stored value.
    String configDirs = System.getenv("XDG_CONFIG_DIRS");
    if (configDirs != null && configDirs.toLowerCase(Locale.ROOT).contains("stylix")) {
      return true;
    }
    return Files.exists(home().resolve(".config").resolve("stylix").resolve("palette.html"));
  }
}
