package com.duckos.theme.palette;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// Role: Derives runtime palette entries from system colors

final class PaletteAssembler {

  // Role: Initialize PaletteAssembler
  private PaletteAssembler() {
    // Stage 1: Prepare state
  }

  // Role: Assemble a palette from system roles and built-ins
  static SystemPalette.Snapshot assemble(
      String source,
      String theme,
      Map<String, String> roles,
      Map<String, Map<String, String>> builtIns) {
    // Stage 1: Prepare state
    Map<String, String> base = builtIns.get(theme);
    if (base == null) {
      base = builtIns.get("dark");
    }
    if (base == null) {
      return null;
    }

    String background =
        first(role(roles, "background", "mBackground"), role(roles, "surface", "mSurface"));
    String surface =
        first(
            role(roles, "surface_container", "mSurfaceContainer", "mSurfaceVariant", "mSurface"),
            role(roles, "surface", "mSurface"),
            background);
    String surfaceLow =
        first(role(roles, "surface_container_low", "mSurfaceContainerLow"), surface);
    String surfaceHigh =
        first(role(roles, "surface_container_high", "mSurfaceContainerHigh"), surface);
    String surfaceHighest =
        first(role(roles, "surface_container_highest", "mSurfaceContainerHighest"), surfaceHigh);
    String surfaceLowest =
        first(role(roles, "surface_container_lowest", "mSurfaceContainerLowest"), background);
    String surfaceBright = first(role(roles, "surface_bright", "mSurfaceBright"), surfaceHigh);
    String onSurface = role(roles, "on_surface", "mOnSurface");
    String onSurfaceVariant =
        first(role(roles, "on_surface_variant", "mOnSurfaceVariant"), onSurface);
    String primary = role(roles, "primary", "mPrimary");
    String onPrimary = role(roles, "on_primary", "mOnPrimary");
    String secondary = role(roles, "secondary", "mSecondary");
    String onSecondary = role(roles, "on_secondary", "mOnSecondary");
    String tertiary = role(roles, "tertiary", "mTertiary");
    String onTertiary = role(roles, "on_tertiary", "mOnTertiary");
    String error = role(roles, "error", "mError");
    String onError = role(roles, "on_error", "mOnError");
    String hover = first(role(roles, "hover", "mHover"), primary);
    String shadow = first(role(roles, "shadow", "mShadow"), background);

    if (background == null
        || onSurface == null
        || primary == null
        || onPrimary == null
        || secondary == null
        || onSecondary == null
        || tertiary == null
        || onTertiary == null
        || error == null
        || onError == null) {
      return null;
    }

    Map<String, String> resolved = new HashMap<>(base);
    put(resolved, "background", background);
    put(resolved, "surface", surface);
    put(resolved, "surface-low", surfaceLow);
    put(resolved, "surface-high", surfaceHigh);
    put(resolved, "surface-highest", surfaceHighest);
    put(resolved, "surface-lowest", surfaceLowest);
    put(resolved, "surface-bright", surfaceBright);
    put(resolved, "on-surface", onSurface);
    put(resolved, "on-surface-variant", onSurfaceVariant);
    put(resolved, "outline", onSurfaceVariant);
    put(
        resolved,
        "outline-variant",
        first(
            role(roles, "outline_variant", "mOutlineVariant", "mOutline"),
            role(roles, "outline", "mOutline")));

    put(resolved, "primary", primary);
    put(resolved, "primary-container", primary);
    put(resolved, "primary-hover", hover);
    put(resolved, "on-primary", onPrimary);
    put(resolved, "on-primary-container", onPrimary);
    put(resolved, "secondary", secondary);
    put(resolved, "on-secondary", onSecondary);
    put(resolved, "tertiary", tertiary);
    put(resolved, "tertiary-container", tertiary);
    put(resolved, "tertiary-hover", mix(tertiary, onTertiary, 0.12));
    put(resolved, "on-tertiary", onTertiary);
    put(resolved, "error", error);
    put(resolved, "error-hover", mix(error, onError, 0.12));
    put(resolved, "on-error", onError);

    put(resolved, "shadow", rgba(shadow, 0.20));
    put(resolved, "shadow-strong", rgba(shadow, 0.30));
    put(resolved, "shadow-medium", rgba(shadow, 0.25));
    put(resolved, "shadow-soft", rgba(shadow, 0.18));
    put(resolved, "primary-soft", rgba(primary, 0.12));
    put(resolved, "primary-border", rgba(primary, 0.38));
    put(resolved, "tertiary-soft", rgba(tertiary, 0.18));
    put(resolved, "error-soft", rgba(error, 0.16));
    put(resolved, "error-border", rgba(error, 0.34));
    put(resolved, "gantt-primary", rgba(primary, 0.28));
    put(resolved, "gantt-tertiary", rgba(tertiary, 0.28));
    put(resolved, "gantt-secondary", rgba(secondary, 0.26));
    put(resolved, "gantt-error", rgba(error, 0.32));
    put(resolved, "gantt-surface", rgba(surfaceHigh, 0.55));
    put(resolved, "ring-empty", rgba(surfaceLow, 0.65));
    return new SystemPalette.Snapshot(source, theme, resolved);
  }

  // Role: Pick the first matching palette role
  static String role(Map<String, String> roles, String... names) {
    // Stage 1: Prepare state
    for (String name : names) {
      String value = roles.get(name);
      if (value != null && !value.isBlank()) {
        return value.trim();
      }
    }
    return null;
  }

  // Role: Return the first non-empty value
  static String first(String... values) {
    // Stage 1: Prepare state
    for (String value : values) {
      if (value != null && !value.isBlank()) {
        return value.trim();
      }
    }
    return null;
  }

  // Role: Resolve a palette resource key
  static String resource(Map<String, String> resources, String key) {
    // Stage 1: Prepare state
    return first(resources.get(key));
  }

  // Role: Store a palette entry when a value exists
  private static void put(Map<String, String> palette, String key, String value) {
    // Stage 1: Prepare state
    if (value != null) {
      palette.put(key, value);
    }
  }

  // Role: Parse a color into RGB components
  private static int[] parseRgb(String value) {
    // Stage 1: Prepare state
    if (value == null) {
      return null;
    }
    String text = value.trim();
    if (text.startsWith("#")) {
      text = text.substring(1);
    }
    if (text.length() == 3) {
      char[] shortForm = text.toCharArray();
      text =
          ""
              + shortForm[0]
              + shortForm[0]
              + shortForm[1]
              + shortForm[1]
              + shortForm[2]
              + shortForm[2];
    }
    if (text.length() != 6 && text.length() != 8) {
      return null;
    }
    try {
      int rgb = (int) Long.parseLong(text.substring(0, 6), 16);
      return new int[] {rgb >> 16 & 0xff, rgb >> 8 & 0xff, rgb & 0xff};
    } catch (NumberFormatException exception) {
      return null;
    }
  }

  // Role: Blend a color with alpha for CSS output
  private static String rgba(String color, double alpha) {
    // Stage 1: Prepare state
    int[] rgb = parseRgb(color);
    return rgb == null
        ? null
        : String.format(Locale.ROOT, "rgba(%d,%d,%d,%.2f)", rgb[0], rgb[1], rgb[2], alpha);
  }

  // Role: Mix two colors by weight
  private static String mix(String from, String to, double weight) {
    // Stage 1: Prepare state
    int[] start = parseRgb(from);
    int[] end = parseRgb(to);
    if (start == null || end == null) {
      return from;
    }
    int[] mixed = new int[3];
    for (int channel = 0; channel < 3; channel++) {
      mixed[channel] = (int) Math.round(start[channel] * (1 - weight) + end[channel] * weight);
    }
    return String.format(Locale.ROOT, "#%02x%02x%02x", mixed[0], mixed[1], mixed[2]);
  }

  // Role: Compute perceived color brightness
  static double luminance(String color) {
    // Stage 1: Prepare state
    int[] rgb = parseRgb(color);
    if (rgb == null) {
      return 0;
    }
    return (0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]) / 255;
  }
}
