# HeapEntry

> JavaFX-backed row model describing one node of the displayed Tier 2 priority heap.

## Location

`src/main/java/com/duckos/data/HeapEntry.java`

## Dependencies

- `javafx.beans.property.IntegerProperty`, `javafx.beans.property.SimpleIntegerProperty` — numeric node attributes.
- `javafx.beans.property.StringProperty`, `javafx.beans.property.SimpleStringProperty` — text attributes.

## Fields and constants

All six fields are `private final` JavaFX properties, initialized at declaration with a bean, name, and default value.

- `StringProperty pid` (property `pid`, default `"P1"`) — process identifier of the node.
- `StringProperty role` (property `role`, default `"Heap[0] · Root Node"`) — human-readable heap position, for example root or child.
- `IntegerProperty basePriority` (property `basePriority`, default `1`) — configured, non-aged priority of the process.
- `IntegerProperty wait` (property `wait`, default `0`) — accumulated Tier 2 wait used for aging.
- `IntegerProperty effectivePriority` (property `effectivePriority`, default `1`) — priority after aging, used for ordering.
- `StringProperty colorKey` (property `colorKey`, default `"PRIMARY"`) — semantic color identifier used by the view.

## API and hooks

- `HeapEntry(String pid, String role, int basePriority, int wait, int effectivePriority, String colorKey)` — public constructor that sets each property to the supplied value.
- `String getPid()` / `StringProperty pidProperty()`.
- `String getRole()` / `StringProperty roleProperty()`.
- `int getBasePriority()` / `IntegerProperty basePriorityProperty()`.
- `int getWait()` / `IntegerProperty waitProperty()`.
- `int getEffectivePriority()` / `IntegerProperty effectivePriorityProperty()`.
- `String getColorKey()` / `StringProperty colorKeyProperty()`.

## How it works

`HeapEntry` is a plain display model. The property defaults only apply to freshly constructed objects that are never reconfigured; the constructor immediately overwrites all six values with its arguments. No arithmetic, clamping, or sorting is implemented in this class.

`SimulationViews.updateDynamic` builds these rows for the queue architecture view from the current `TickSnapshot`. For each PID in `snapshot.tier2Pids()`, it looks up the matching `ProcessControlBlock` in a PID-indexed map, derives the node role from the index (`"Heap[0] · Root Node"` for index 0 and `"Heap[n] · Child"` otherwise), and fills base priority, wait, effective priority, and color key. The resulting list is stored in an `ObservableList<HeapEntry>` exposed as `heapEntries()`. `QueueArchitectureController` listens to that list and calls `renderHeap()` to rebuild the heap visualization, iterating each `HeapEntry` to render its node.

The entries represent the visual form of the Tier 2 effective-priority heap; the actual ordering decision is made by the scheduler, not by this row model.

## Inputs and outputs

- Inputs: PID, role text, base priority, wait, effective priority, and color key from the constructor.
- Outputs: observable property values consumed by the heap rendering code in the queue architecture view.

## Events, state, and threading

Each field is observable through its JavaFX property, so external listeners can attach to them. No listeners are registered inside `HeapEntry`, and there is no internal event dispatch. The class is mutable via the property setters and, as with other JavaFX property beans, should be used on the JavaFX application thread when bound to UI nodes.

## Invariants and edge cases

- The property fields are `final`; only their contained values can change.
- Constructor arguments are assigned verbatim, including negative numbers or null strings; the class does not normalize them.
- The root/child role is entirely a display string; no invariant guarantees that a root entry is first in the list beyond the view's construction order.
- Default values `"P1"`, `"Heap[0] · Root Node"`, priority `1`, wait `0`, and `"PRIMARY"` appear only before the constructor runs.

## Related files

- `src/main/java/com/duckos/model/state/SimulationViews.java` — creates heap entries from snapshot data.
- `src/main/java/com/duckos/controllers/queues/QueueArchitectureController.java` — renders each entry as a heap node.
- `src/main/java/com/duckos/data/TickSnapshot.java` — provides the PIDs and priority maps used to populate entries.
- `src/main/java/com/duckos/data/ProcessControlBlock.java` — source of base priority and color key for a heap node.

## Verification

- `FxmlCheck` — would cover this type through the heap rendering in `QueueArchitectureController`.
