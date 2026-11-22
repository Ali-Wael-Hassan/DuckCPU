package com.duckos.theme.palette;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Filesystem and environment lookups for system palette sources. */
final class PalettePaths {

  private PalettePaths() {
  }

  static Path noctaliaConfig() {
    String override = env("NOCTALIA_CONFIG_HOME");
    if (override != null) {
      return Path.of(override, "noctalia");
    }
    return Path.of(envOr("XDG_CONFIG_HOME", home().resolve(".config").toString()), "noctalia");
  }

  static Path noctaliaState() {
    String override = env("NOCTALIA_STATE_HOME");
    if (override != null) {
      return Path.of(override, "noctalia");
    }
    return Path.of(envOr("XDG_STATE_HOME", home().resolve(".local").resolve("state").toString()),
        "noctalia");
  }

  static Path home() {
    return Path.of(System.getProperty("user.home", "."));
  }

  static String env(String name) {
    String value = System.getenv(name);
    return value == null || value.isBlank() ? null : value.trim();
  }

  static String envOr(String name, String fallback) {
    String value = env(name);
    return value == null ? fallback : value;
  }

  static String trimToNull(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  static String normalizeTheme(String value) {
    if (value != null && value.toLowerCase(Locale.ROOT).contains("light")) {
      return "light";
    }
    return "dark";
  }

  static boolean isStylix() {
    String configDirs = System.getenv("XDG_CONFIG_DIRS");
    if (configDirs != null && configDirs.toLowerCase(Locale.ROOT).contains("stylix")) {
      return true;
    }
    return Files.exists(home().resolve(".config").resolve("stylix").resolve("palette.html"));
  }
}
