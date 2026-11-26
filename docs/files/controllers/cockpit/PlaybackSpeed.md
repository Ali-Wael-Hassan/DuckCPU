# PlaybackSpeed

> Package-private helper that maps the cockpit speed spinner value to a JavaFX animation rate.

## Location

`src/main/java/com/duckos/controllers/cockpit/PlaybackSpeed.java`

## Dependencies

- `javafx.beans.binding.Bindings`, `DoubleBinding` — build an observable rate from the speed value.
- `javafx.beans.value.ObservableValue` — source type for the spinner value property.

## Fields and constants

None. The class has only static helpers and a private constructor.

## API and hooks

- `static DoubleBinding rateBinding(ObservableValue<Integer> speed)` — returns a binding that follows `speed` and converts each value to an animation rate.
- `static int normalize(Integer value)` — returns `1` for null or non-positive values, otherwise the value itself.

## How it works

`rateBinding` calls `Bindings.createDoubleBinding` with the supplied property as its dependency. On every change it reads `speed.getValue()`, passes it through `normalize`, and exposes the result as a `double`. A null spinner value, zero, or a negative value becomes rate `1`, so the ticker never divides by zero or runs backwards.

`CockpitPlayback` binds `ticker.rateProperty()` to this binding once during construction. Changing the spinner therefore retimes the existing `Timeline` immediately without rebuilding it or resetting its position.

## Inputs and outputs

- Inputs: an `ObservableValue<Integer>`, normally `Spinner.valueProperty()`.
- Outputs: a `DoubleBinding` yielding a positive animation rate.

## Events, state, and threading

The returned binding is lazy and invalidates when its source property changes. It holds no thread or lifecycle state. The binding is evaluated on the JavaFX Application Thread when the bound animation reads its rate.

## Invariants and edge cases

- The helper class cannot be instantiated.
- Null, zero, and negative speeds all normalize to `1`.
- One and only one dependency is observed: the supplied speed property.
- No animation object is created or owned here; `CockpitPlayback` owns the ticker.

## Related files

- `src/main/java/com/duckos/controllers/cockpit/CockpitPlayback.java` — binds the ticker rate to this helper.
- `src/main/java/com/duckos/controllers/cockpit/SimulationCockpitController.java` — installs the spinner value factory that feeds this helper.

## Verification

- `SpeedRateProbe` covers rates `1`, `8`, `null`, and a negative value.
