# QueueEntry

> JavaFX-backed row model for a single visual slot in the ring, Tier 1 queue, or Tier 2 queue.

## Location

`src/main/java/com/duckos/data/QueueEntry.java`

## Dependencies

- `javafx.beans.property.DoubleProperty`, `javafx.beans.property.SimpleDoubleProperty` — progress value.
- `javafx.beans.property.StringProperty`, `javafx.beans.property.SimpleStringProperty` — text fields.

## Fields and constants

All fields are `private final` JavaFX properties declared with a bean, name, and default value.

- `StringProperty pid` (property `pid`, default `"Ø"`) — PID shown in the slot, or the empty-slot marker.
- `StringProperty badge` (property `badge`, default `"In Slice"`) — short status badge, for example head, idle, or slice usage.
- `StringProperty detail` (property `detail`, default `"Empty slot"`) — secondary explanatory text.
- `StringProperty colorKey` (property `colorKey`, default `"OUTLINE"`) — semantic color identifier.
- `DoubleProperty progress` (property `progress`, default `0`) — normalized progress value used by the view.

## API and hooks

- `QueueEntry(String pid, String badge, String detail, String colorKey, double progress)` — public constructor that sets all five fields and clamps `progress` to the inclusive range `0–1` using `Math.max(0, Math.min(1, progress))`.
- `String getPid()` / `StringProperty pidProperty()`.
- `String getBadge()` / `StringProperty badgeProperty()`.
- `String getDetail()` / `StringProperty detailProperty()`.
- `String getColorKey()` / `StringProperty colorKeyProperty()`.
- `double getProgress()` / `DoubleProperty progressProperty()`.

## How it works

`QueueEntry` is a reusable display row with no notion of a specific queue. `SimulationViews.updateTick` creates three distinct sets of entries from the current `TickSnapshot`:

- Ring slots: eight fixed slots. Slots filled from `snapshot.tier1Pids()` use badge `"Head"` for index 0 and `"Ready"` otherwise, detail `"Slot n"`, the process's color key, and progress `1`; unused slots use PID `"Ø"`, badge `"-"`, detail `"Empty slot"`, color key `"OUTLINE"`, and progress `0`.
- Tier 1 entries: one per Tier 1 PID, with badge text of the form `Slice used/quantumτ used`, detail `Remaining Burst: nτ`, and progress `used / max(1, quantum)`. An empty list is replaced by a single idle entry with detail `"No ready processes"`.
- Tier 2 entries: one per Tier 2 PID, with badge `Eff Prio: n`, detail `Wait: nτ · Base: n`, and progress `min(1, wait / max(1, agingDivisor))`. An empty list is replaced by an idle entry with detail `"No demoted processes"`.

`SimulationViews` stores these in `ObservableList<QueueEntry>` instances named `ringSlots()`, `tier1Entries()`, and `tier2Entries()`. `SimulationCockpitController` listens to the latter two lists and asks `CockpitRenderer.renderQueueCards` to rebuild cards. `QueueArchitectureController` listens to `ringSlots()` to redraw the ring and also renders tier cards from `QueueEntry` objects. The class itself performs no scheduling computation beyond clamping progress.

## Inputs and outputs

- Inputs: PID, badge, detail, color key, and raw progress from the constructor.
- Outputs: observable property values consumed by ring and queue card renderers.

## Events, state, and threading

Values are held in JavaFX properties and are mutable through those property objects. The class declares no listeners and no event dispatch; list-level listeners live in `SimulationViews` consumers and the controllers. Intended use is on the JavaFX application thread.

## Invariants and edge cases

- The constructor clamps progress into `[0, 1]`, but later calls to `progressProperty().set(...)` bypass that clamp because the property itself has no validator.
- Empty slots consistently use PID `"Ø"` and color key `"OUTLINE"`, a convention established by `SimulationViews` rather than enforced by this class.
- String fields accept any value, including null; no parsing or formatting occurs here.
- The same entry type is reused for three visual contexts, so the meaning of badge and detail is defined by the constructing view.

## Related files

- `src/main/java/com/duckos/model/state/SimulationViews.java` — constructs all three sets of queue entries.
- `src/main/java/com/duckos/controllers/cockpit/CockpitRenderer.java` — renders queue cards from entries.
- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — listens to Tier 1 and Tier 2 entry lists.
- `src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java` — renders ring slots and queue cards.
- `src/main/java/com/duckos/data/TickSnapshot.java` — supplies PIDs used to populate entries.

## Verification

- `FxmlCheck` — would cover this type through ring and queue card rendering in the cockpit and queue architecture controllers.
