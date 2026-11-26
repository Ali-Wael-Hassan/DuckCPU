# Gantt implementation

The Gantt is a single horizontal timeline. It expands to the width required by
the simulation horizon; it does not create vertical process rows, wrap onto
multiple lines, or shrink to fit the viewport. The surrounding page scrolls
horizontally.

## Source files

- [CockpitRenderer](files/controllers/cockpit/CockpitRenderer.md) — owns ruler, block geometry, labels, and playhead coordinate.
- [CockpitPlayback](files/controllers/cockpit/CockpitPlayback.md) — owns ticker and playhead animation.
- [SimulationCockpitController](files/controllers/cockpit/SimulationCockpitController.md) — installs listeners and triggers redraws.
- [SimulationCockpit.fxml](files/resources/views/SimulationCockpit.md) — declares `timeRuler`, `ganttContainer`, `ganttBlocks`, and `playhead`.
- [theme-template.css](files/resources/css/theme-template.md) — supplies block, label, ruler, and playhead styles.

## Geometry constants

`CockpitRenderer` defines:

| Constant          | Value | Use                                                                    |
| ----------------- | ----- | ---------------------------------------------------------------------- |
| `TICK_WIDTH`      | `64`  | Pixels per simulation tick. Shared by ruler labels and segment starts. |
| `BLOCK_GAP`       | `16`  | Gap between adjacent Gantt cells; also subtracted from cell width.     |
| `PLAYHEAD_HEIGHT` | `48`  | Playhead height in pixels.                                             |

## Timeline data

`SimulationViews.updateStatic()` copies `result.timeline()` into
`SimulationState.timelineSegments`. If the result is shorter than `maxTick`, it
appends a `FUTURE` segment labeled `SCHEDULED`. `timelineSpan` becomes
`max(maxTick, result.totalTicks())`.

Each `TimelineSegment` carries `start`, `duration`, `kind`, `label`, `detail`,
and `colorKey`. The renderer uses `start` and `duration` for geometry, `label`
for text, and `colorKey` for the style class. It does not render `detail`.

## Ruler

`CockpitRenderer.renderRuler()`:

1. Uses `span = max(1, state.getTimelineSpan())`.
2. Computes `timelineWidth = TICK_WIDTH * span` (`64 * span`).
3. Sets min, preferred, and max widths on `timeRuler` and `ganttContainer`.
4. Clears existing tick labels.
5. Adds one `Label` per tick with text `String.format("%02d", tick)`.
6. Calls `configureTickWidth()` to set min/pref/max width to `64` and center alignment.
7. Adds the `accent` style class to the label matching `state.getTick()`.

The CSS rule `.time-ruler .label` also declares `-fx-pref-width: 64px`, keeping
FXML/CSS and renderer geometry consistent.

## Blocks

`CockpitRenderer.renderTimeline()`:

1. Clears `ganttBlocks`.
2. Sets `ganttBlocks.setSpacing(BLOCK_GAP)` so the renderer owns gap behavior.
3. Sorts segments by `TimelineSegment::getStart`.
4. Expands local span to `max(timelineSpan, segment.getEnd())`, then at least 1.
5. Sets the same expanding width on `ganttBlocks` and `ganttContainer`.
6. For each segment:
   - `start = max(0, segment.getStart())`
   - `end = min(span, segment.getEnd())`
   - skip when `end <= start`
   - `width = max(1, TICK_WIDTH * (end - start) - BLOCK_GAP)`
   - `offset = TICK_WIDTH * max(0, start - cursor)`
   - create a `Region` with style classes `gantt-block` and `gantt-<colorKey.toLowerCase()>`
   - create a `VBox` with one `Label` whose text is exactly `segment.getLabel()`
   - wrap background and text in a `StackPane`, set alignment `CENTER_LEFT`
   - set `translateX` to `offset`, min/pref width to `width`, and add to the `HBox`
   - advance `cursor = max(cursor, end)`

The subtraction of `BLOCK_GAP` from cell width is what keeps segment starts on
ruler ticks: the `HBox` inserts the gap between cells, while `translateX`
accounts for idle ticks before a segment.

## Labels

A block shows only the raw segment label:

- `PROCESS` segments show the PID, such as `P1`.
- `CS`, `IDLE`, and `FUTURE` segments show their own kind label.
- Arrival time, process type, and remaining burst are not drawn inside blocks.

The old two-line detail label and `.gantt-detail` CSS rule were removed.
Process type remains visible in the legend, config page, telemetry table, and
CSV export; it is simply not present in Gantt cells.

`.gantt-label` uses JetBrains Mono/Consolas/monospace at 11px, bold, with
`0 12px` padding and the `on-surface` palette color.

## Playhead

`updatePlayhead()` sets the playhead alignment to `CENTER_LEFT`, height to
`PLAYHEAD_HEIGHT`, `translateX` to `playheadX(state.getTick())`, and visibility
to `state.getTick() <= state.getTimelineSpan()`.

`playheadX(value)` returns `TICK_WIDTH * value`. It only changes `translateX`;
the playhead never moves vertically.

`CockpitPlayback.animateTick(from, to)` creates a `Timeline` from
`renderer.playheadX(from)` to `renderer.playheadX(to)` with EASE_BOTH
interpolation. Motion duration is clamped between 80ms and 260ms:

```text
BASE_TICK_MILLIS / speed * 0.6 = 1000 / speed * 0.6
```

It also pulses both queue card containers with a fade from 0.45 opacity and a
6-pixel upward translate.

## Redraw triggers

`SimulationCockpitController` redraws ruler and Gantt when:

- `timelineSegments` changes.
- `timelineSpan` changes.
- `ganttContainer` width changes.
- a `SimulationChange.CONFIG` or `SimulationChange.RESET` notification arrives.

A plain `TICK` change redraws the ruler (to move the `accent` label) and queue
cards. The playhead motion is handled separately by the tick animation.

## Invariants

- Ruler tick width and Gantt tick width are both 64px.
- Segment start coordinates derive from `start`, not from list position.
- The timeline is horizontal only; no vertical rows or shrink-to-fit behavior.
- Blocks use semantic color keys such as `PRIMARY`, `TERTIARY`, `SECONDARY`, `ERROR`, `SURFACE`, and `BACKGROUND`. FUTURE blocks use `.gantt-block.gantt-background` so `{{background}}` and opacity 1 override the generic `.gantt-block` opacity.
- No hardcoded palette hex or rgba literals appear in Java sources.

## Verification

The structural checks used during development assert:

- one cell per segment,
- cell widths equal `duration * 64 - 16`,
- `ganttBlocks.getSpacing() == 16`,
- second segment gap equals `startDelta * 64`,
- ruler and Gantt share the 64px tick,
- ruler and Gantt expand horizontally,
- each block has exactly one label showing only the PID/kind text.

Expected proof outputs:

```text
GANTT_DYNAMIC_OK secondGapPx=192.0
FXML_OK theme=dark label=◐  Theme: System Colors (Noctalia · Dark)
```
