package com.duckos.theme.palette;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

// Role: Reads palette data from system and wallpaper sources

final class PaletteSources {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  // Role: Initialize PaletteSources
  private PaletteSources() {
    // Stage 1: Prepare state
  }

  // Role: Build a palette snapshot from Noctalia settings
  static SystemPalette.Snapshot fromNoctalia(
      Map<String, String> config,
      Path settings,
      String fallback,
      Map<String, Map<String, String>> builtIns) {
    // Stage 1: Prepare state
    String theme = PalettePaths.normalizeTheme(config.getOrDefault("mode", fallback));
    String source = PalettePaths.trimToNull(config.get("source"));

    if ("wallpaper".equals(source)) {
      Map<String, String> wallpaper = readTomlSection(settings, "wallpaper.default");
      if (wallpaper.isEmpty()) {
        wallpaper = readTomlSection(settings, "wallpaper.last");
      }
      String image = PalettePaths.trimToNull(wallpaper.get("path"));
      if (image != null) {
        JsonNode generated =
            generateFromWallpaper(image, PalettePaths.trimToNull(config.get("wallpaper_scheme")));
        Map<String, String> roles = flatten(generated, theme);
        if (roles != null) {
          return PaletteAssembler.assemble("Noctalia", theme, roles, builtIns);
        }
      }
    }

    String community = PalettePaths.trimToNull(config.get("community_palette"));
    if (community != null) {
      Path paletteFile =
          PalettePaths.noctaliaState().resolve("community-palettes").resolve(community + ".json");
      Map<String, String> roles = readPaletteVariant(paletteFile, theme);
      if (roles != null) {
        return PaletteAssembler.assemble("Noctalia " + community, theme, roles, builtIns);
      }
    }

    String custom = PalettePaths.trimToNull(config.get("custom_palette"));
    if (custom != null) {
      Path paletteFile =
          PalettePaths.noctaliaConfig().resolve("palettes").resolve(custom + ".json");
      Map<String, String> roles = readPaletteVariant(paletteFile, theme);
      if (roles != null) {
        return PaletteAssembler.assemble("Noctalia " + custom, theme, roles, builtIns);
      }
    }
    return null;
  }

  // Role: Build a palette snapshot from Xresources
  static SystemPalette.Snapshot fromXresources(Map<String, Map<String, String>> builtIns) {
    // Stage 1: Prepare state
    Path path = PalettePaths.home().resolve(".Xresources");
    if (!Files.isRegularFile(path)) {
      return null;
    }
    Map<String, String> resources = new LinkedHashMap<>();
    try {
      for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
        int separator = line.indexOf(':');
        if (separator < 0 || line.trim().startsWith("!")) {
          continue;
        }
        String key = line.substring(0, separator).trim();
        while (key.startsWith("*")) {
          key = key.substring(1);
        }
        if (key.startsWith(".")) {
          key = key.substring(1);
        }
        String value = line.substring(separator + 1).trim();
        if (!key.isEmpty() && !value.isEmpty()) {
          resources.put(key, value);
        }
      }
    } catch (IOException exception) {
      return null;
    }

    String background =
        PaletteAssembler.first(
            PaletteAssembler.resource(resources, "background"),
            PaletteAssembler.resource(resources, "color0"));
    if (background == null) {
      return null;
    }
    String theme = PaletteAssembler.luminance(background) >= 0.5 ? "light" : "dark";
    String foreground = PaletteAssembler.resource(resources, "foreground");
    Map<String, String> roles = new LinkedHashMap<>();
    roles.put("background", background);
    roles.put(
        "surface",
        PaletteAssembler.first(PaletteAssembler.resource(resources, "color0"), background));
    roles.put(
        "surface_container",
        PaletteAssembler.first(
            PaletteAssembler.resource(resources, "color18"),
            PaletteAssembler.resource(resources, "color0"),
            background));
    roles.put(
        "surface_container_low",
        PaletteAssembler.first(PaletteAssembler.resource(resources, "color0"), background));
    roles.put(
        "surface_container_high",
        PaletteAssembler.first(
            PaletteAssembler.resource(resources, "color19"),
            PaletteAssembler.resource(resources, "color18"),
            PaletteAssembler.resource(resources, "color7"),
            background));
    roles.put(
        "surface_container_highest",
        PaletteAssembler.first(
            PaletteAssembler.resource(resources, "color20"),
            PaletteAssembler.resource(resources, "color19"),
            PaletteAssembler.resource(resources, "color7"),
            background));
    roles.put(
        "surface_container_lowest",
        PaletteAssembler.first(PaletteAssembler.resource(resources, "color0"), background));
    roles.put(
        "on_surface",
        PaletteAssembler.first(foreground, PaletteAssembler.resource(resources, "color7")));
    roles.put(
        "on_surface_variant",
        PaletteAssembler.first(PaletteAssembler.resource(resources, "color7"), foreground));
    roles.put(
        "outline_variant",
        PaletteAssembler.first(
            PaletteAssembler.resource(resources, "color8"),
            PaletteAssembler.resource(resources, "color7")));
    roles.put(
        "primary",
        PaletteAssembler.first(
            PaletteAssembler.resource(resources, "color12"),
            PaletteAssembler.resource(resources, "color4")));
    roles.put("on_primary", background);
    roles.put(
        "secondary",
        PaletteAssembler.first(
            PaletteAssembler.resource(resources, "color13"),
            PaletteAssembler.resource(resources, "color5")));
    roles.put("on_secondary", background);
    roles.put(
        "tertiary",
        PaletteAssembler.first(
            PaletteAssembler.resource(resources, "color14"),
            PaletteAssembler.resource(resources, "color6")));
    roles.put("on_tertiary", background);
    roles.put(
        "error",
        PaletteAssembler.first(
            PaletteAssembler.resource(resources, "color1"),
            PaletteAssembler.resource(resources, "color9")));
    roles.put("on_error", background);
    roles.put(
        "hover",
        PaletteAssembler.first(
            PaletteAssembler.resource(resources, "color20"),
            PaletteAssembler.resource(resources, "color12")));
    roles.put("shadow", background);
    return PaletteAssembler.assemble(
        PalettePaths.isStylix() ? "Stylix" : "Xresources", theme, roles, builtIns);
  }

  // Role: Derive a palette from wallpaper colors
  private static JsonNode generateFromWallpaper(String image, String scheme) {
    // Stage 1: Prepare state
    List<String> command = new ArrayList<>();
    command.add("noctalia");
    command.add("theme");
    command.add(image);
    if (scheme != null) {
      command.add("--scheme");
      command.add(scheme);
    }
    command.add("--both");
    try {
      Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
      if (!process.waitFor(3, TimeUnit.SECONDS)) {
        process.destroyForcibly();
        return null;
      }
      String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
      return process.exitValue() == 0 ? MAPPER.readTree(output) : null;
    } catch (IOException exception) {
      return null;
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      return null;
    }
  }

  // Role: Read one palette variant from disk
  private static Map<String, String> readPaletteVariant(Path path, String theme) {
    // Stage 1: Prepare state
    if (!Files.isRegularFile(path)) {
      return null;
    }
    try {
      return flatten(MAPPER.readTree(Files.readString(path, StandardCharsets.UTF_8)), theme);
    } catch (IOException exception) {
      return null;
    }
  }

  // Role: Flatten nested palette JSON into key-value pairs
  private static Map<String, String> flatten(JsonNode root, String theme) {
    // Stage 1: Prepare state
    if (root == null || !root.isObject()) {
      return null;
    }
    JsonNode variant = root.get(theme);
    if (variant == null || !variant.isObject()) {
      variant = root.get("dark");
    }
    if (variant == null || !variant.isObject()) {
      variant = root;
    }
    Map<String, String> roles = new LinkedHashMap<>();
    Iterator<Entry<String, JsonNode>> fields = variant.fields();
    while (fields.hasNext()) {
      Entry<String, JsonNode> field = fields.next();
      if (field.getValue().isValueNode()) {
        String value = field.getValue().asText();
        if (!value.isBlank()) {
          roles.put(field.getKey(), value.trim());
        }
      }
    }
    return roles.isEmpty() ? null : roles;
  }

  // Role: Read one section from a TOML file
  static Map<String, String> readTomlSection(Path path, String section) {
    // Stage 1: Prepare state
    Map<String, String> values = new LinkedHashMap<>();
    if (path == null || !Files.isRegularFile(path)) {
      return values;
    }
    String current = "";
    try {
      for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
        String trimmed = line.trim();
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
          current = trimmed.substring(1, trimmed.length() - 1).trim();
          continue;
        }
        if (!current.equals(section) || trimmed.isEmpty() || trimmed.startsWith("#")) {
          continue;
        }
        int separator = trimmed.indexOf('=');
        if (separator < 0) {
          continue;
        }
        String key = trimmed.substring(0, separator).trim();
        String value = trimmed.substring(separator + 1).trim();
        if (value.length() >= 2
            && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")))) {
          value = value.substring(1, value.length() - 1);
        }
        values.put(key, value);
      }
    } catch (IOException exception) {
      // A missing or unreadable source simply means another palette source should be
      // tried
    }
    return values;
  }
}
