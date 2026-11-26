# DuckOS Kernel Simulator documentation

This documentation set describes the current DuckOS simulator implementation: its
build, architecture, per-file responsibilities, and the three subsystems that
need the most explanation (Gantt rendering, scheduling, and theming).

The project is a JavaFX 21 desktop application. It reads process specifications
from a configuration page, runs one of two standalone schedulers, and renders
the resulting per-tick simulation in a cockpit view. A singleton
`SimulationState` holds the canonical configuration and derived projections;
controllers bind JavaFX controls to those properties.

## Scope

The documentation covers every source and build file currently in the tree:

- 39 Java files, including `module-info.java`
- 4 FXML views
- 2 resources: `theme-template.css` and `themes.json`
- `pom.xml`
- `shell.nix`

Generated build output is excluded. `src/reference.md` was referenced in the
original documentation plan but is not present in the current tree, so it has
no page. Likewise, older notes mention a `DummyScheduler.java`; that file does
not exist and is not documented.

## Build and run

The project targets Java 21 and uses Maven. `shell.nix` provides a Nix dev
shell with JDK 21, Maven, and the native JavaFX libraries.

```sh
nix-shell            # optional, if using Nix
mvn clean package
mvn javafx:run
```

The `javafx-maven-plugin` in `pom.xml` declares `com.duckos.App` as the main
class.

## Documentation map

- [Architecture](architecture.md) — layering, data flow, state pipeline, playback, and theming.
- Scheduling guides:
  - [Shortest-Job First](scheduling/sjf.md) — preemptive shortest-remaining-time dispatch.
  - [ACS Tier 1](scheduling/acs-tier-1.md) — round-robin ring and quantum exhaustion.
  - [ACS Tier 2](scheduling/acs-tier-2.md) — priority dispatch and the non-preemptive core lock.
  - [ACS Tier 3](scheduling/acs-tier-3.md) — aging on Tier 2 waiters.
- [Test cases](testcases.md) — two worked ACS traces with expected timelines and metrics.
- [Scheduler contract](scheduler-contract.md) — the standalone `Scheduler` API and result assembly.
- [File index](file-index.md) — every in-scope file with a one-line role and a link to its page.
- [Gantt implementation](gantt.md) — ruler alignment, segment geometry, labels, and playhead behavior.
- [Theme pipeline](theme.md) — palette JSON, runtime palette assembly, generated CSS, and mode switching.
- [Testing and verification](testing.md) — build command, structural harness checks, and reference traces.

## Suggested reading order

1. [Architecture](architecture.md) for the full picture.
2. `pom.xml`, `shell.nix`, `src/main/java/module-info.java`, and `src/main/java/com/duckos/App.java` for build, module, and startup.
3. `src/main/java/com/duckos/enums/` for the shared vocabulary, then `src/main/java/com/duckos/data/` for the value types. Start with `ProcessControlBlock.java`, `SimulationConfig.java`, `SimulationResult.java`, `TickSnapshot.java`, and `TimelineSegment.java`.
4. [Scheduler contract](scheduler-contract.md) for the standalone scheduler boundary and shared helpers.
5. [Shortest-Job First](scheduling/sjf.md) with `src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java`.
6. [ACS Tier 1](scheduling/acs-tier-1.md) for arrivals, the round-robin ring, and demotion.
7. [ACS Tier 2](scheduling/acs-tier-2.md) for priority selection and the core lock.
8. [ACS Tier 3](scheduling/acs-tier-3.md) for the aging formula and worked decisions.
9. [Test cases](testcases.md) for the two expected ACS traces.
10. `src/main/java/com/duckos/model/state/`: `SimulationState.java`, `SimulationViews.java`, `SimulationTexts.java`, then `SimulationQueries.java`.
11. Controllers: `MainController.java`, `SimulationCockpitController.java`, `CockpitRenderer.java`, `CockpitPlayback.java`, `PlaybackSpeed.java`, `TestCaseConfigController.java`, and `QueueArchitectureController.java`.
12. FXML views under `src/main/resources/com/duckos/views/` to match controls to controller fields.
13. [Gantt implementation](gantt.md) with `CockpitRenderer.java` again for ruler and segment geometry.
14. [Theme pipeline](theme.md) with `ThemeManager.java` and `src/main/java/com/duckos/theme/palette/`.
15. [Testing and verification](testing.md) and [File index](file-index.md) for checks and lookup.

## Conventions

Per-file pages use backticked source paths rather than links, so they remain
readable in plain Markdown viewers. The [file index](file-index.md) owns all
links to per-file pages. Paths are relative to the repository root unless a
page says otherwise. Java sources carry a one-line `// Role:` comment above
each type and method, plus `// Stage N:` comments inside non-accessor method
bodies. Javadoc blocks are removed, and no comment ends with a period; use the
`// Role:` and `// Stage N:` lines as anchors while reading code.
