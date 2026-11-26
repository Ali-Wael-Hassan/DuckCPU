# CockpitRenderer

> Package-private renderer that builds the cockpit's Gantt blocks, time ruler, legend, queue cards, playhead position, and trade-off chart.

## Location

`src/main/java/com/duckos/controllers/cockpit/CockpitRenderer.java`

## Dependencies

- `com.duckos.data.ProcessControlBlock`, `QueueEntry`, `TimelineSegment` — model objects rendered into nodes.
- `com.duckos.model.state.SimulationState` — source of timeline, ruler span, ticks, queues, processes, and legend data.
- `com.duckos.theme.ThemeManager` — supplies canvas colors and inline accent colors.
- `java.util.Comparator`, `java.util.List` — sort and hold timeline segments.
- `javafx.geometry.Pos`, `javafx.scene.canvas.Canvas`, `GraphicsContext`, `javafx.scene.control.Label`, `ProgressBar`, `javafx.scene.layout.HBox`, `Region`, `StackPane`, `VBox` — generated JavaFX nodes.

## Fields and constants

- `TICK_WIDTH = 64` — pixels per simulation tick, shared by blocks, ruler labels, and playhead math.
- `BLOCK_GAP = 16` — horizontal gap between Gantt cells and container spacing.
- `PLAYHEAD_HEIGHT = 48` — preferred height of the playhead region.
- `GANTT_STYLE_PREFIX = "gantt-"`, `LEGEND_STYLE_PREFIX = "legend-"`, `ACCENT_STYLE = "accent"`.
- `CS_LABEL = "●  CS Overhead"`, `CS_COLOR_KEY = "ERROR"` — fixed legend entry for context-switch overhead.
- `state` — final `SimulationState` supplied by the controller.

## API and hooks

- `CockpitRenderer(SimulationState state)` — package-private constructor.
- `void renderRuler(HBox timeRuler, StackPane ganttContainer)` — builds tick labels aligned with the timeline.
- `void renderLegend(HBox legendItems)` — builds per-process and CS-overhead legend entries.
- `void renderTimeline(HBox ganttBlocks, StackPane ganttContainer, Region playhead)` — builds the Gantt strip.
- `void updatePlayhead(Region playhead, StackPane ganttContainer)` — positions and shows/hides the playhead.
- `double playheadX(int value)` — x-coordinate helper, `TICK_WIDTH * value`.
- `void renderQueueCards(VBox tier1Items, VBox tier2Items)` — rebuilds both queue card lists.
- `void drawTradeoffChart(Canvas tradeoffCanvas)` — draws the canvas chart.
- Private helpers: `configureWidths`, `configureTickWidth`, `legendEntry`, `createQueueCard`.

## How it works

The Gantt behavior is driven by the live `TimelineSegment` list in state. `renderTimeline` clears `ganttBlocks`, sets its spacing to `BLOCK_GAP`, and makes a new list of segments sorted by `TimelineSegment::getStart` with `Comparator.comparingInt`. It computes the span as the maximum of `state.getTimelineSpan()` and every segment's end, clamped to at least 1, then sets `timelineWidth = TICK_WIDTH * span`. `configureWidths` assigns that width as min/preferred/max on both the blocks `HBox` and the `StackPane` container, so the strip expands horizontally; the blocks are aligned `CENTER_LEFT` in the container.

For each sorted segment, `start` is clamped to at least 0 and `end` to at most the span; segments with `end <= start` are skipped. Cell width is `max(1, TICK_WIDTH * (end - start) - BLOCK_GAP)` — the duration in ticks times the tick width, minus the gap. The x offset is `TICK_WIDTH * max(0, start - cursor)`, where `cursor` starts at 0 and is advanced to `max(cursor, end)` after each segment. In other words, the offset is derived from the gap between the previous segment's end and the next segment's start, keeping segment starts on ruler ticks despite the HBox gap. Each cell is a `StackPane` containing a background `Region` styled `"gantt-block"` plus `"gantt-" + colorKey.toLowerCase()`, and a `VBox` with a single `Label` whose text is the raw `segment.getLabel()` — the renderer does not rewrite or decorate it, so labels appear exactly as supplied by the model (`PID`, `CS`, `IDLE`, `FUTURE`). The content is aligned `CENTER_LEFT`, the cell's translate X is the computed offset, and its min/preferred width is the computed cell width. The method finishes by calling `updatePlayhead`.

`renderRuler` uses `max(1, state.getTimelineSpan())` for its span and the same `TICK_WIDTH * span` width configuration on the ruler and container, so ruler labels and blocks share one expanding width. It creates one centered label per tick, formatted as two-digit numbers (`%02d`), each fixed to `TICK_WIDTH`; the label for `state.getTick()` receives the `"accent"` class. Because both strips use the same total and per-tick widths, ruler labels remain aligned with segment starts.

`updatePlayhead` aligns the playhead `CENTER_LEFT`, sets a preferred height of `PLAYHEAD_HEIGHT`, sets its translate X to `playheadX(state.getTick())`, and makes it visible only when the tick is within `state.getTimelineSpan()`. `playheadX` is purely x-based: it returns `TICK_WIDTH * value` and performs no vertical positioning.

`renderLegend` rebuilds one `"legend-<colorKey>"` entry per process using the PID, type label, and color key, then appends the fixed CS overhead entry. `renderQueueCards` replaces tier-1 and tier-2 VBox children with cards built by `createQueueCard`: a `"queue-card"` VBox with a header HBox containing a color-tinted PID label (`"text-" + colorKey.toLowerCase()`) and a badge, a `"mini-progress"` `ProgressBar` whose `-fx-accent` is `ThemeManager.color(colorKey)`, and a detail label. `drawTradeoffChart` returns when the canvas width is at most 1, clears it, and uses `ThemeManager.paint("PRIMARY")` and `paint("ERROR")` to draw a translucent band, a vertical marker, two quadratic curves, and two endpoint dots.

## Inputs and outputs

- Inputs: `SimulationState` timeline segments, span, tick, process list, queue entries, and theme-aware color keys via `ThemeManager`.
- Outputs: Gantt `StackPane` cells, ruler labels, legend labels, queue card nodes, a positioned playhead, and a painted trade-off canvas.

## Events, state, and threading

The renderer owns no listeners, properties, or threads; it is called synchronously by `SimulationCockpitController` from initialization, state/property/list listeners, and resize listeners. It always rebuilds node lists from the current state rather than incrementally mutating them. Theme colors are read at render time, so a theme change followed by the controller's CONFIG re-render updates canvas and inline colors.

## Invariants and edge cases

- `TICK_WIDTH = 64` and `BLOCK_GAP = 16` are consistent across blocks, ruler labels, and playhead math.
- Segment order is always sorted by start, never by insertion order.
- Cell width is duration-based minus the gap, with a minimum of 1 pixel.
- Offsets come from gaps between the prior end and the next start, accumulated through `cursor`.
- Labels are emitted raw from `TimelineSegment.getLabel()`.
- The timeline strip and ruler use identical expanding widths for alignment.
- Nonpositive-length, out-of-range segments are skipped or clamped to the span.
- The playhead moves only along the x axis and hides beyond the timeline span.
- All render methods return early when their target node is null, and the chart also guards tiny widths.

## Related files

- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — creates this renderer and calls its render methods.
- `src/main/java/com/duckos/controllers/cockpit/CockpitPlayback.java` — uses `playheadX` for animation coordinates.
- `src/main/java/com/duckos/data/TimelineSegment.java` — source of start, end, color key, and raw label.
- `src/main/java/com/duckos/theme/ThemeManager.java` — color source for canvas strokes and progress accents.

## Verification

- `ThemeCheck` for the palette values used in canvas and accent colors; no dedicated FXML harness for this class.
