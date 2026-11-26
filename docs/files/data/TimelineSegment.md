# TimelineSegment

> Immutable, compressed segment of the simulation timeline used to draw the cockpit activity strip.

## Location

`src/main/java/com/duckos/data/TimelineSegment.java`

## Dependencies

- None. The file declares no imports and uses only Java language features.

## Fields and constants

All six fields are `private final`.

- `int start` — first tick covered by the segment.
- `int duration` — number of ticks covered.
- `String kind` — segment category, for example a PID, a context-switch marker, an idle marker, or `"FUTURE"`.
- `String label` — primary display text, typically a PID or status.
- `String detail` — secondary display text, for example a tick range.
- `String colorKey` — semantic color identifier used by the renderer.

## API and hooks

- `TimelineSegment(int start, int duration, String kind, String label, String detail, String colorKey)` — public constructor assigning all six fields.
- `int getStart()`.
- `int getDuration()`.
- `int getEnd()` — derived as `start + duration`.
- `String getKind()`.
- `String getLabel()`.
- `String getDetail()`.
- `String getColorKey()`.

## How it works

`Scheduler.compress` converts the per-tick `TickSlot` list into timeline segments by scanning consecutive slots and merging those whose `kind`, `pid`, and `detail` all match. Each run becomes one `TimelineSegment` with `start` set to the first slot's tick, `duration` set to the number of merged slots, `kind` set to the slot kind, `label` set to the slot PID, `detail` set to the slot detail, and `colorKey` set to the slot color key. This reduces a long uninterrupted execution or idle period to a single drawable block.

`SimulationViews.updateStatic` copies `SimulationResult.timeline()` into an observable list. If the timeline ends before the configured `maxTick`, it appends a synthetic `"FUTURE"` segment with label `"SCHEDULED"`, detail `Ttotal–TmaxTick`, and color key `"BACKGROUND"` so the strip can show the remaining unscheduled capacity. `SimulationCockpitController` listens to the observable timeline list and triggers a redraw; `CockpitRenderer` sorts segments by `getStart()` and uses `getEnd()` to place each block.

## Inputs and outputs

- Inputs: start tick, duration, kind, label, detail, and color key from the constructor.
- Outputs: immutable display data plus the derived end tick for the timeline renderer.

## Events, state, and threading

`TimelineSegment` is immutable and thread-safe. It declares no properties, listeners, or events. Changes to the timeline as a whole are handled by the observable list in `SimulationViews` and the list change listener in `SimulationCockpitController`.

## Invariants and edge cases

- `getEnd()` is exclusive: a segment starting at tick `s` with duration `d` covers `s` through `s + d - 1`.
- No validation is applied; a negative duration would produce an end before the start.
- Compression groups by kind, PID, and detail, so adjacent execution slots with different detail text are not merged even if the same process is running.
- The synthetic future segment is added by the view, not the scheduler, and is not part of `SimulationResult.timeline()`.
- Segments are sorted by `CockpitRenderer`, not by this class; the result list from `compress` is already in start order.

## Related files

- `src/main/java/com/duckos/model/scheduler/Scheduler.java` — compresses tick slots into segments.
- `src/main/java/com/duckos/data/SimulationResult.java` — stores the timeline list.
- `src/main/java/com/duckos/model/state/SimulationViews.java` — exposes the observable timeline and appends a future segment.
- `src/main/java/com/duckos/controllers/cockpit/CockpitRenderer.java` — sorts and renders segments.
- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — listens for timeline changes.

## Verification

- `FxmlCheck` — would cover this type through the cockpit timeline rendering in `CockpitRenderer`.
