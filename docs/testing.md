# Testing and verification

## Committed build checks

There is no unit-test source tree under `src/test`. The committed verification
path is the Maven build:

```sh
mvn clean package
```

With Nix, the equivalent development shell is:

```sh
nix-shell
mvn clean package
mvn javafx:run
```

`pom.xml` sets Java 21, JavaFX 21.0.10, Jackson 2.19.2, the Maven compiler
plugin, and the JavaFX Maven plugin with `com.duckos.App` as the main class.

## Worked scheduler traces

The [test cases](testcases.md) page holds the two reference ACS traces. It is
the fastest check for Tier 1 demotion, Tier 2 dispatch, context-switch timing,
and Tier 3 aging decisions. The algorithm walkthroughs are linked from that
page.

## Structural harnesses

During development, eight external Java harnesses were used to prove behavior
that FXML and JavaFX layout make awkward to unit test. These harnesses are not
checked into the repository; they are stage-local tools. If recreated, compile
them against the compiled application classes, the Jackson classpath, and the full OpenJFX
21.0.10 module path. FXML loading also requires JavaFX internal packages to be
exported to the unnamed module.

| Harness             | What it checks                                                                                              | Expected output                                                                                                                |
| ------------------- | ----------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------ |
| `CommandStateCheck` | Initial state after construction; no tick history recorded during initialization.                           | `COMMAND_STATE_OK tick=0`                                                                                                      |
| `StateCheck`        | State observers, scheduler tick counts, and ACS demotion count.                                             | `STATE_OK observerChanges=3 acsTicks=18 sjfTicks=18 acsDemotions=2`                                                            |
| `ThemeCheck`        | System palette resolution and generated label/colors.                                                       | `THEME_OK system=dark paletteLabel=◐  Theme: System Colors (Noctalia · Dark) palettePrimary=#c3c7cc paletteBackground=#131314` |
| `FxmlCheck`         | FXML loading, tick/block counts, 64px ruler alignment, legend count, play glyph, and telemetry Type column. | `FXML_OK theme=dark label=◐  Theme: System Colors (Noctalia · Dark)`                                                           |
| `GanttCheck`        | Dynamic segment starts, 64px tick width, 16px gap, horizontal expansion, PID-only labels.                   | `GANTT_DYNAMIC_OK secondGapPx=192.0`                                                                                           |
| `SpeedRateProbe`    | Ticker rate binding for speeds `1`, `8`, `null`, and a negative value.                                      | `RESULT: GREEN`                                                                                                                |
| `ThemeApplyProbe`   | FX-thread time spent in `ThemeManager.apply()` with a slow `gsettings` stub.                                | `RESULT: GREEN`                                                                                                                |
| `ThemeRefreshProbe` | Background refresh publishes a changed system theme.                                                        | `RESULT: GREEN`                                                                                                                |

A typical harness compile command uses:

```sh
javac \
  --module-path "$(find /home/duck/.m2/repository/org/openjfx -name 'javafx-*-21.0.10*.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' | paste -sd:)" \
  --add-modules javafx.controls,javafx.fxml,javafx.graphics \
  -cp "<compiled-classes>:<jackson-classpath>" \
  -d <harness-classes> <harness-sources>
```

FXML harness runs additionally need `--add-exports` for the `com/sun/javafx`
packages from `javafx.base`, `javafx.graphics`, `javafx.controls`, and
`javafx.fxml`.

## Documentation checks

After changing docs, verify:

1. Every in-scope file in [the file index](file-index.md) has a documentation page.
2. Every link in `docs/` resolves to an existing Markdown file.
3. No documentation references generated build output as an input source.
4. No Java source was modified by documentation work.
5. `mvn -q clean package` remains green.
6. If source or resource files change, rerun the five structural harnesses above.

`src/reference.md` and `DummyScheduler.java` are intentionally not documented
because neither file exists in the current tree.
