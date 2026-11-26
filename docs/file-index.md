# File index

Every source and build file currently in the tree has one entry here. Generated
build output is excluded. `src/reference.md` and `DummyScheduler.java` were mentioned in
older notes but are not present, so they have no entries.

## Application and controllers

| Source file                                                                     | Documentation                                                                           | Role                                                          |
| ------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------- | ------------------------------------------------------------- |
| `src/main/java/module-info.java`                                                | [module-info](files/module-info.md)                                                     | Declares the JavaFX/Jackson module and FXML open packages.    |
| `src/main/java/com/duckos/App.java`                                             | [App](files/App.md)                                                                     | JavaFX entry point; creates scene and attaches theme.         |
| `src/main/java/com/duckos/controllers/MainController.java`                      | [MainController](files/controllers/MainController.md)                                   | Shell bindings, page navigation, and controller lifecycle.    |
| `src/main/java/com/duckos/controllers/SimulationViewController.java`            | [SimulationViewController](files/controllers/SimulationViewController.md)               | Page lifecycle interface with `dispose()`.                    |
| `src/main/java/com/duckos/controllers/config/TestCaseConfigController.java`     | [TestCaseConfigController](files/controllers/config/TestCaseConfigController.md)        | Edits process specs and simulation parameters.                |
| `src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java`  | [QueueArchitectureController](files/controllers/queues/QueueArchitectureController.md)  | Renders queue internals tables.                               |
| `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` | [SimulationCockpitController](files/controllers/cockpit/SimulationCockpitController.md) | Main simulation page bindings, actions, and listeners.        |
| `src/main/java/com/duckos/controllers/cockpit/CockpitRenderer.java`             | [CockpitRenderer](files/controllers/cockpit/CockpitRenderer.md)                         | Draws ruler, Gantt, legend, playhead, queue cards, and chart. |
| `src/main/java/com/duckos/controllers/cockpit/CockpitPlayback.java`             | [CockpitPlayback](files/controllers/cockpit/CockpitPlayback.md)                         | Owns ticker, playhead motion, and queue pulses.               |
| `src/main/java/com/duckos/controllers/cockpit/PlaybackSpeed.java`               | [PlaybackSpeed](files/controllers/cockpit/PlaybackSpeed.md)                             | Maps spinner values to ticker animation rates.                |

## Enums

| Source file                                            | Documentation                                       | Role                                              |
| ------------------------------------------------------ | --------------------------------------------------- | ------------------------------------------------- |
| `src/main/java/com/duckos/enums/Algorithm.java`        | [Algorithm](files/enums/Algorithm.md)               | Selects ACS or SJF.                               |
| `src/main/java/com/duckos/enums/Preset.java`           | [Preset](files/enums/Preset.md)                     | Baseline, active, and custom workload identities. |
| `src/main/java/com/duckos/enums/ProcessState.java`     | [ProcessState](files/enums/ProcessState.md)         | Process lifecycle states.                         |
| `src/main/java/com/duckos/enums/ProcessTier.java`      | [ProcessTier](files/enums/ProcessTier.md)           | Tier 1 or Tier 2 identity.                        |
| `src/main/java/com/duckos/enums/ProcessType.java`      | [ProcessType](files/enums/ProcessType.md)           | CPU, interactive, or batch presentation type.     |
| `src/main/java/com/duckos/enums/SimulationChange.java` | [SimulationChange](files/enums/SimulationChange.md) | Change notification kinds.                        |
| `src/main/java/com/duckos/enums/ThemeMode.java`        | [ThemeMode](files/enums/ThemeMode.md)               | Theme mode enum and cycle order.                  |

## Data

| Source file                                              | Documentation                                            | Role                                        |
| -------------------------------------------------------- | -------------------------------------------------------- | ------------------------------------------- |
| `src/main/java/com/duckos/data/DemotionMatrixRow.java`   | [DemotionMatrixRow](files/data/DemotionMatrixRow.md)     | Table row built from a tick snapshot.       |
| `src/main/java/com/duckos/data/HeapEntry.java`           | [HeapEntry](files/data/HeapEntry.md)                     | Table row for Tier 2 heap order.            |
| `src/main/java/com/duckos/data/PcbRow.java`              | [PcbRow](files/data/PcbRow.md)                           | Table row for simulated PCB values.         |
| `src/main/java/com/duckos/data/ProcessControlBlock.java` | [ProcessControlBlock](files/data/ProcessControlBlock.md) | Process spec and runtime fields.            |
| `src/main/java/com/duckos/data/QueueEntry.java`          | [QueueEntry](files/data/QueueEntry.md)                   | Card model for ring/Tier 1/Tier 2 views.    |
| `src/main/java/com/duckos/data/SimulationConfig.java`    | [SimulationConfig](files/data/SimulationConfig.md)       | Immutable scheduler input record.           |
| `src/main/java/com/duckos/data/SimulationResult.java`    | [SimulationResult](files/data/SimulationResult.md)       | Complete scheduler output record.           |
| `src/main/java/com/duckos/data/TelemetryRow.java`        | [TelemetryRow](files/data/TelemetryRow.md)               | Telemetry table and CSV row.                |
| `src/main/java/com/duckos/data/TickSnapshot.java`        | [TickSnapshot](files/data/TickSnapshot.md)               | Per-tick immutable dispatch/queue snapshot. |
| `src/main/java/com/duckos/data/TimelineSegment.java`     | [TimelineSegment](files/data/TimelineSegment.md)         | Compressed Gantt block.                     |

## State facade

| Source file                                                   | Documentation                                               | Role                                                                         |
| ------------------------------------------------------------- | ----------------------------------------------------------- | ---------------------------------------------------------------------------- |
| `src/main/java/com/duckos/model/state/SimulationState.java`   | [SimulationState](files/model/state/SimulationState.md)     | Singleton state, recompute pipeline, tick history, and change notifications. |
| `src/main/java/com/duckos/model/state/SimulationQueries.java` | [SimulationQueries](files/model/state/SimulationQueries.md) | Read-only snapshot and PID lookups.                                          |
| `src/main/java/com/duckos/model/state/SimulationTexts.java`   | [SimulationTexts](files/model/state/SimulationTexts.md)     | Observable labels and metric formatting.                                     |
| `src/main/java/com/duckos/model/state/SimulationViews.java`   | [SimulationViews](files/model/state/SimulationViews.md)     | Observable list projections and FUTURE padding.                              |

## Schedulers

| Source file                                                                | Documentation                                                                     | Role                                                       |
| -------------------------------------------------------------------------- | --------------------------------------------------------------------------------- | ---------------------------------------------------------- |
| `src/main/java/com/duckos/model/scheduler/Scheduler.java`                  | [Scheduler](files/model/scheduler/Scheduler.md)                                   | Standalone abstract scheduler contract and shared helpers. |
| `src/main/java/com/duckos/model/scheduler/AdaptiveContainerScheduler.java` | [AdaptiveContainerScheduler](files/model/scheduler/AdaptiveContainerScheduler.md) | Tier 1 RR, demotion, Tier 2 lock, and aging.               |
| `src/main/java/com/duckos/model/scheduler/PreemptiveSJF.java`              | [PreemptiveSJF](files/model/scheduler/PreemptiveSJF.md)                           | Shortest remaining time first with preemption.             |

## Theme

| Source file                                                    | Documentation                                               | Role                                                                      |
| -------------------------------------------------------------- | ----------------------------------------------------------- | ------------------------------------------------------------------------- |
| `src/main/java/com/duckos/theme/ThemeManager.java`             | [ThemeManager](files/theme/ThemeManager.md)                 | Cached palette resolution, generated CSS, labels, and background refresh. |
| `src/main/java/com/duckos/theme/palette/PaletteAssembler.java` | [PaletteAssembler](files/theme/palette/PaletteAssembler.md) | Derives semantic palette keys from source roles.                          |
| `src/main/java/com/duckos/theme/palette/PalettePaths.java`     | [PalettePaths](files/theme/palette/PalettePaths.md)         | Resolves Noctalia and Stylix config paths.                                |
| `src/main/java/com/duckos/theme/palette/PaletteSources.java`   | [PaletteSources](files/theme/palette/PaletteSources.md)     | Reads system palette role values.                                         |
| `src/main/java/com/duckos/theme/palette/SystemPalette.java`    | [SystemPalette](files/theme/palette/SystemPalette.md)       | Source/theme/palette snapshot record.                                     |

## Resources

| Source file                                                          | Documentation                                                   | Role                                                      |
| -------------------------------------------------------------------- | --------------------------------------------------------------- | --------------------------------------------------------- |
| `src/main/resources/com/duckos/views/MainLayout.fxml`                | [MainLayout](files/resources/views/MainLayout.md)               | Shell layout and navigation.                              |
| `src/main/resources/com/duckos/views/cockpit/SimulationCockpit.fxml` | [SimulationCockpit](files/resources/views/SimulationCockpit.md) | Cockpit layout with horizontal Gantt and telemetry table. |
| `src/main/resources/com/duckos/views/config/TestCaseConfig.fxml`     | [TestCaseConfig](files/resources/views/TestCaseConfig.md)       | Process and parameter editing layout.                     |
| `src/main/resources/com/duckos/views/queues/QueueArchitecture.fxml`  | [QueueArchitecture](files/resources/views/QueueArchitecture.md) | Queue internals layout.                                   |
| `src/main/resources/com/duckos/css/theme-template.css`               | [theme-template](files/resources/css/theme-template.md)         | All style rules with palette placeholders.                |
| `src/main/resources/com/duckos/css/themes.json`                      | [themes](files/resources/css/themes.md)                         | Built-in dark and light palettes.                         |

## Build files

| Source file | Documentation                 | Role                                                           |
| ----------- | ----------------------------- | -------------------------------------------------------------- |
| `pom.xml`   | [pom](files/build/pom.md)     | Maven coordinates, Java 21, dependencies, and plugins.         |
| `shell.nix` | [shell](files/build/shell.md) | Nix dev shell with JDK 21, Maven, and native JavaFX libraries. |
