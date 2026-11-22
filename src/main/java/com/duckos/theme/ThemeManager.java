package com.duckos.theme;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.duckos.theme.palette.SystemPalette;

import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.Scene;
import javafx.scene.paint.Color;

/**
 * Singleton theme service. Built-in palettes live in {@code themes.json};
 * system palettes are
 * derived at runtime from Noctalia or Stylix. This class resolves either into a
 * generated stylesheet
 * and exposes theme colors to canvas/inline code.
 */
public final class ThemeManager {

  private static final ThemeManager INSTANCE = new ThemeManager();
  private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([a-z0-9-]+)\\s*\\}\\}");
  private static final String PALETTE_RESOURCE = "/com/duckos/css/themes.json";
  private static final String TEMPLATE_RESOURCE = "/com/duckos/css/theme-template.css";

  private final ObjectMapper mapper = new ObjectMapper();
  private final ObjectProperty<ThemeMode> mode = new SimpleObjectProperty<>(this, "mode", ThemeMode.SYSTEM);
  private final ObjectProperty<String> resolvedTheme = new SimpleObjectProperty<>(this, "resolvedTheme", "dark");
  private final StringProperty label = new SimpleStringProperty(this, "label", "Theme: System");

  private Map<String, Map<String, String>> palettes = Map.of();
  private volatile SystemPalette.Snapshot systemPalette;
  private final String template;
  private Scene scene;
  private Path stylesheet;
  private boolean watcherStarted;

  private ThemeManager() {
    palettes = loadPalettes();
    template = loadTemplate();
    mode.addListener((obs, oldValue, newValue) -> apply());
    resolvedTheme.addListener((obs, oldValue, newValue) -> updateLabel());
    updateLabel();
  }

  public static ThemeManager getInstance() {
    return INSTANCE;
  }

  /**
   * Attach the main scene; subsequent theme changes are applied to that scene.
   */
  public void attachScene(Scene scene) {
    this.scene = scene;
    apply();
    startSystemWatcher();
  }

  public ThemeMode getMode() {
    return mode.get();
  }

  public void setMode(ThemeMode value) {
    mode.set(value == null ? ThemeMode.SYSTEM : value);
  }

  public ObjectProperty<ThemeMode> modeProperty() {
    return mode;
  }

  public ObjectProperty<String> resolvedThemeProperty() {
    return resolvedTheme;
  }

  public String getResolvedTheme() {
    return resolvedTheme.get();
  }

  public StringProperty labelProperty() {
    return label;
  }

  public String getLabel() {
    return label.get();
  }

  /** Cycle System → System Colors → Light → Dark → System. */
  public void cycle() {
    ThemeMode[] modes = ThemeMode.values();
    setMode(modes[(getMode().ordinal() + 1) % modes.length]);
  }

  /** Resolve a semantic color key from the active palette. */
  public String color(String key) {
    String normalized = key == null ? "outline"
        : key.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    Map<String, String> palette = activePalette();
    String value = palette.get(normalized);
    if (value == null) {
      value = palette.get("outline");
    }
    if (value == null) {
      throw new IllegalStateException("Theme palette is missing color key: " + key);
    }
    return value;
  }

  /** JavaFX color view of a palette value. */
  public Color paint(String key) {
    return Color.web(color(key));
  }

  private void apply() {
    String detected;
    if (getMode() == ThemeMode.SYSTEM_PALETTE) {
      systemPalette = SystemPalette.load(detectSystemTheme(), palettes);
      detected = systemPalette.theme();
    } else {
      systemPalette = null;
      detected = getMode() == ThemeMode.SYSTEM
          ? detectSystemTheme()
          : getMode().name().toLowerCase(Locale.ROOT);
    }
    resolvedTheme.set(detected);
    updateLabel();
    if (scene == null) {
      return;
    }
    try {
      if (stylesheet == null) {
        stylesheet = Files.createTempFile("duckos-theme-", ".css");
        stylesheet.toFile().deleteOnExit();
      }
      Files.writeString(stylesheet, generatedCss(), StandardCharsets.UTF_8);
      scene.getStylesheets().setAll(stylesheet.toUri().toASCIIString());
    } catch (IOException exception) {
      throw new IllegalStateException("Cannot generate the application stylesheet", exception);
    }
  }

  private String generatedCss() {
    Map<String, String> palette = activePalette();
    Matcher matcher = PLACEHOLDER.matcher(template);
    StringBuffer buffer = new StringBuffer();
    while (matcher.find()) {
      String value = palette.getOrDefault(matcher.group(1), palette.get("outline"));
      matcher.appendReplacement(buffer,
          Matcher.quoteReplacement(value == null ? "" : value));
    }
    matcher.appendTail(buffer);
    return buffer.toString();
  }

  private Map<String, String> activePalette() {
    Map<String, String> palette = getMode() == ThemeMode.SYSTEM_PALETTE && systemPalette != null
        ? systemPalette.palette()
        : palettes.get(resolvedTheme.get());
    if (palette == null) {
      palette = palettes.get("dark");
    }
    if (palette == null) {
      throw new IllegalStateException("No theme palettes were loaded");
    }
    return palette;
  }

  private void updateLabel() {
    String source = switch (getMode()) {
      case SYSTEM -> "System";
      case SYSTEM_PALETTE -> "System Colors";
      case LIGHT -> "Light";
      case DARK -> "Dark";
    };
    String suffix = switch (getMode()) {
      case SYSTEM -> " (" + capitalize(resolvedTheme.get()) + ")";
      case SYSTEM_PALETTE -> systemPalette == null ? ""
          : " (" + systemPalette.source() + " · " + capitalize(systemPalette.theme()) + ")";
      default -> "";
    };
    label.set("◐  Theme: " + source + suffix);
  }

  private static String capitalize(String value) {
    return value == null || value.isEmpty()
        ? value
        : Character.toUpperCase(value.charAt(0)) + value.substring(1);
  }

  private Map<String, Map<String, String>> loadPalettes() {
    try (InputStream input = ThemeManager.class.getResourceAsStream(PALETTE_RESOURCE)) {
      if (input == null) {
        throw new IllegalStateException("Missing theme resource: " + PALETTE_RESOURCE);
      }
      return mapper.readValue(input,
          new TypeReference<Map<String, Map<String, String>>>() {
          });
    } catch (IOException exception) {
      throw new IllegalStateException("Cannot read theme palettes", exception);
    }
  }

  private String loadTemplate() {
    try (InputStream input = ThemeManager.class.getResourceAsStream(TEMPLATE_RESOURCE)) {
      if (input == null) {
        throw new IllegalStateException("Missing theme resource: " + TEMPLATE_RESOURCE);
      }
      return new String(input.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException exception) {
      throw new IllegalStateException("Cannot read theme template", exception);
    }
  }

  /**
   * JavaFX 21 has no public color-scheme preference API, so system mode is
   * inferred from OS env
   * variables, desktop settings, and common configuration files.
   */
  private String detectSystemTheme() {
    String explicit = env("DUCKOS_THEME");
    if (isThemeName(explicit)) {
      return explicit.toLowerCase(Locale.ROOT).contains("dark") ? "dark" : "light";
    }

    String gtkTheme = env("GTK_THEME");
    if (gtkTheme != null && gtkTheme.toLowerCase(Locale.ROOT).contains("dark")) {
      return "dark";
    }
    if (gtkTheme != null && gtkTheme.toLowerCase(Locale.ROOT).contains("light")) {
      return "light";
    }

    String appearance = System.getProperty("apple.awt.Application.Appearance", "");
    if (appearance.toLowerCase(Locale.ROOT).contains("dark")) {
      return "dark";
    }
    if (appearance.toLowerCase(Locale.ROOT).contains("light")) {
      return "light";
    }

    String colorScheme = command("gsettings", "get", "org.gnome.desktop.interface", "color-scheme");
    if (isThemeName(colorScheme)) {
      return colorScheme.contains("dark") ? "dark" : "light";
    }
    String gnomeTheme = command("gsettings", "get", "org.gnome.desktop.interface", "gtk-theme");
    if (mentionsDark(gnomeTheme)) {
      return "dark";
    }
    if (mentionsLight(gnomeTheme)) {
      return "light";
    }

    Path config = Path.of(System.getProperty("user.home"), ".config");
    if (fileContains(config.resolve("gtk-3.0/settings.ini"), "prefer-dark-theme=true")
        || fileContains(config.resolve("gtk-4.0/settings.ini"), "prefer-dark-theme=true")
        || mentionsDark(readSmallFile(config.resolve("gtk-3.0/settings.ini")))
        || mentionsDark(readSmallFile(config.resolve("kdeglobals")))) {
      return "dark";
    }
    if (mentionsLight(readSmallFile(config.resolve("gtk-3.0/settings.ini")))
        || mentionsLight(readSmallFile(config.resolve("kdeglobals")))) {
      return "light";
    }
    return "dark";
  }

  private void startSystemWatcher() {
    if (watcherStarted) {
      return;
    }
    watcherStarted = true;
    Thread watcher = new Thread(() -> {
      while (!Thread.currentThread().isInterrupted()) {
        try {
          Thread.sleep(20_000);
        } catch (InterruptedException exception) {
          return;
        }
        ThemeMode current = getMode();
        if (current == ThemeMode.SYSTEM) {
          if (!detectSystemTheme().equals(resolvedTheme.get())) {
            Platform.runLater(this::apply);
          }
        } else if (current == ThemeMode.SYSTEM_PALETTE) {
          SystemPalette.Snapshot refreshed = SystemPalette.load(detectSystemTheme(), palettes);
          if (systemPalette == null || !refreshed.palette().equals(systemPalette.palette())
              || !refreshed.source().equals(systemPalette.source())
              || !refreshed.theme().equals(systemPalette.theme())) {
            Platform.runLater(this::apply);
          }
        }
      }
    }, "duckos-system-theme-watcher");
    watcher.setDaemon(true);
    watcher.start();
  }

  private static boolean isThemeName(String value) {
    if (value == null) {
      return false;
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    return normalized.contains("dark") || normalized.contains("light");
  }

  private static boolean mentionsDark(String value) {
    return value != null && value.toLowerCase(Locale.ROOT).contains("dark");
  }

  private static boolean mentionsLight(String value) {
    return value != null && value.toLowerCase(Locale.ROOT).contains("light");
  }

  private static String env(String name) {
    String value = System.getenv(name);
    return value == null || value.isBlank() ? null : value.trim();
  }

  private static String command(String... parts) {
    try {
      Process process = new ProcessBuilder(parts).redirectErrorStream(true).start();
      if (!process.waitFor(1, TimeUnit.SECONDS)) {
        process.destroyForcibly();
        return null;
      }
      return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
    } catch (IOException | InterruptedException exception) {
      if (exception instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      return null;
    }
  }

  private static String readSmallFile(Path path) {
    try {
      return Files.isRegularFile(path) ? Files.readString(path) : null;
    } catch (IOException exception) {
      return null;
    }
  }

  private static boolean fileContains(Path path, String needle) {
    String content = readSmallFile(path);
    return content != null && content.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
  }
}
