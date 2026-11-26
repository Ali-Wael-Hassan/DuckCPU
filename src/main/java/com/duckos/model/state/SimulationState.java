package com.duckos.model.state;

import com.duckos.enums.Algorithm;
import com.duckos.data.DemotionMatrixRow;
import com.duckos.data.HeapEntry;
import com.duckos.data.PcbRow;
import com.duckos.enums.Preset;
import com.duckos.data.ProcessControlBlock;
import com.duckos.enums.ProcessType;
import com.duckos.data.QueueEntry;
import com.duckos.enums.SimulationChange;
import com.duckos.data.SimulationConfig;
import com.duckos.data.SimulationResult;
import com.duckos.data.TelemetryRow;
import com.duckos.data.TimelineSegment;
import com.duckos.model.scheduler.AdaptiveContainerScheduler;
import com.duckos.model.scheduler.PreemptiveSJF;
import com.duckos.model.scheduler.Scheduler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;

// Role: Owns observable simulation state and recomputes results

/**
 * Singleton in-memory source of truth. The config page owns the canonical
 * process list; both schedulers derive a full per-tick simulation from it and
 * every view renders a different projection of that single result
 * Views observe the model through their controllers
 */
public final class SimulationState {

  private static final int DEFAULT_QUANTUM = 3;
  private static final int MIN_QUANTUM = 1;
  private static final int MAX_QUANTUM = 32;
  private static final int DEFAULT_CONTEXT_SWITCH = 1;
  private static final int MIN_CONTEXT_SWITCH = 0;
  private static final int MAX_CONTEXT_SWITCH = 16;
  private static final int DEFAULT_AGING_DIVISOR = 4;
  private static final int MIN_AGING_DIVISOR = 1;
  private static final int MAX_AGING_DIVISOR = 64;
  private static final int DEFAULT_TICK = 11;
  private static final int DEFAULT_MAX_TICK = 20;
  private static final String DEFAULT_WORKLOAD = "TC-02 (CS=1, Active)";
  private static final String TEST_CASE_ONE_WORKLOAD = "TC-01 (CS=0)";
  private static final String CUSTOM_WORKLOAD = "Custom Workload";
  private static final Random RANDOM = new Random();
  private static final SimulationState INSTANCE = new SimulationState();

  // Role: Return the singleton instance
  public static SimulationState getInstance() {
    // Stage 1: Read the stored value
    return INSTANCE;
  }

  private final SimulationTexts texts = new SimulationTexts();
  private final SimulationViews views = new SimulationViews();
  private final List<Consumer<SimulationChange>> changeListeners = new ArrayList<>();
  private final Deque<Integer> undoStack = new ArrayDeque<>();
  private final Deque<Integer> redoStack = new ArrayDeque<>();
  private final BooleanProperty canUndo = new SimpleBooleanProperty(this, "canUndo");
  private final BooleanProperty canRedo = new SimpleBooleanProperty(this, "canRedo");
  private boolean initializing = true;
  private SimulationResult result;

  private final ObjectProperty<Algorithm> algorithm = new SimpleObjectProperty<>(this, "algorithm", Algorithm.ACS);
  private final IntegerProperty quantum = new SimpleIntegerProperty(this, "quantum", DEFAULT_QUANTUM);
  private final IntegerProperty contextSwitch = new SimpleIntegerProperty(this, "contextSwitch",
      DEFAULT_CONTEXT_SWITCH);
  private final IntegerProperty agingDivisor = new SimpleIntegerProperty(this, "agingDivisor", DEFAULT_AGING_DIVISOR);
  private final IntegerProperty tick = new SimpleIntegerProperty(this, "tick", DEFAULT_TICK);
  private final IntegerProperty maxTick = new SimpleIntegerProperty(this, "maxTick", DEFAULT_MAX_TICK);
  private final BooleanProperty running = new SimpleBooleanProperty(this, "running", false);
  private final ObjectProperty<Preset> preset = new SimpleObjectProperty<>(this, "preset", Preset.ACTIVE);
  private final StringProperty workload = new SimpleStringProperty(this, "workload", DEFAULT_WORKLOAD);

  private final ObservableList<ProcessControlBlock> processes = FXCollections.observableArrayList();

  // Role: Initialize SimulationState
  private SimulationState() {
    // Stage 1: Prepare state.
    processes.addListener((ListChangeListener<ProcessControlBlock>) change -> recompute());
    algorithm.addListener((obs, oldValue, newValue) -> recompute());
    quantum.addListener((obs, oldValue, newValue) -> recompute());
    contextSwitch.addListener((obs, oldValue, newValue) -> recompute());
    agingDivisor.addListener((obs, oldValue, newValue) -> recompute());
    tick.addListener((obs, oldValue, newValue) -> {
      if (initializing) {
        return;
      }
      refreshTickViews();
      notifyChangeListeners(SimulationChange.TICK);
    });
    workload.addListener((obs, oldValue, newValue) -> texts.update(this));
    preset.addListener((obs, oldValue, newValue) -> texts.update(this));
    resetDefaults();
    initializing = false;
    recompute();
  }

  // Role: Register a simulation change listener
  public void addChangeListener(Consumer<SimulationChange> listener) {
    // Stage 1: Prepare state.
    changeListeners.remove(listener);
    changeListeners.add(listener);
  }

  // Role: Remove a simulation change listener
  public void removeChangeListener(Consumer<SimulationChange> listener) {
    // Stage 1: Prepare state.
    changeListeners.remove(listener);
  }

  // Role: Notify listeners of a model change
  private void notifyChangeListeners(SimulationChange change) {
    // Stage 1: Prepare state
    for (Consumer<SimulationChange> listener : List.copyOf(changeListeners)) {
      listener.accept(change);
    }
  }

  // Role: Restore default parameters and processes
  public void resetDefaults() {
    // Stage 1: Prepare state.
    algorithm.set(Algorithm.ACS);
    quantum.set(DEFAULT_QUANTUM);
    contextSwitch.set(DEFAULT_CONTEXT_SWITCH);
    agingDivisor.set(DEFAULT_AGING_DIVISOR);
    applyTick(DEFAULT_TICK);
    setRunning(false);
    applyPreset(Preset.ACTIVE);
  }

  // Role: Apply a named workload preset
  public void applyPreset(Preset value) {
    // Stage 1: Prepare state.
    preset.set(value);
    switch (value) {
      case BASELINE -> {
        quantum.set(DEFAULT_QUANTUM);
        contextSwitch.set(MIN_CONTEXT_SWITCH);
        agingDivisor.set(DEFAULT_AGING_DIVISOR);
        workload.set(TEST_CASE_ONE_WORKLOAD);
        setProcesses(
            new ProcessControlBlock("P1", 0, 4, 2, ProcessType.CPU_BOUND),
            new ProcessControlBlock("P2", 1, 7, 3, ProcessType.INTERACTIVE),
            new ProcessControlBlock("P3", 3, 2, 1, ProcessType.BATCH));
      }
      case ACTIVE -> {
        quantum.set(DEFAULT_QUANTUM);
        contextSwitch.set(DEFAULT_CONTEXT_SWITCH);
        agingDivisor.set(DEFAULT_AGING_DIVISOR);
        workload.set(DEFAULT_WORKLOAD);
        setProcesses(
            new ProcessControlBlock("P1", 0, 5, 4, ProcessType.CPU_BOUND),
            new ProcessControlBlock("P2", 1, 6, 2, ProcessType.INTERACTIVE),
            new ProcessControlBlock("P3", 4, 4, 3, ProcessType.BATCH));
      }
      case CUSTOM -> workload.set(CUSTOM_WORKLOAD);
    }
    recompute();
  }

  // Role: Mark the workload as custom
  /** Mark config as user-defined without overwriting numeric values. */
  public void markCustom() {
    // Stage 1: Prepare state.
    preset.set(Preset.CUSTOM);
    workload.set(CUSTOM_WORKLOAD);
    recompute();
  }

  // Role: Generate a random workload
  public void randomizeWorkload() {
    // Stage 1: Prepare state.
    int index = 0;
    for (ProcessControlBlock process : processes) {
      process.setArrival(index == 0 ? 0 : RANDOM.nextInt(6));
      process.setBurst(2 + RANDOM.nextInt(8));
      process.setPriority(1 + RANDOM.nextInt(5));
      process.setType(ProcessType.fromIndex(index));
      index++;
    }
    markCustom();
  }

  // Role: Add a process row to the workload
  public void addProcess() {
    // Stage 1: Prepare state.
    int number = processes.size() + 1;
    String pid = "P" + number;
    while (hasPid(pid)) {
      number++;
      pid = "P" + number;
    }
    processes.add(new ProcessControlBlock(pid, number - 1, 2 + RANDOM.nextInt(6),
        1 + RANDOM.nextInt(5), ProcessType.fromIndex(number - 1)));
    markCustom();
  }

  // Role: Remove a process from the workload
  public void removeProcess(ProcessControlBlock process) {
    // Stage 1: Prepare state.
    if (processes.size() > 1) {
      processes.remove(process);
      markCustom();
    }
  }

  // Role: Advance the simulation by one tick
  public void advanceTick() {
    // Stage 1: Prepare state.
    int current = tick.get();
    int limit = Math.max(maxTick.get(), timelineSpanProperty().get());
    if (current < limit) {
      applyTickWithHistory(current + 1);
    } else {
      setRunning(false);
    }
  }

  // Role: Move back one tick in history
  public void stepBack() {
    // Stage 1: Prepare state.
    undo();
  }

  // Role: Move forward one tick in history
  public void stepForward() {
    // Stage 1: Prepare state
    if (!redo()) {
      advanceTick();
    }
  }

  // Role: Undo the last tick change
  public boolean undo() {
    // Stage 1: Prepare state
    if (undoStack.isEmpty()) {
      return false;
    }
    int previous = undoStack.pop();
    redoStack.push(tick.get());
    applyTick(previous);
    refreshHistory();
    return true;
  }

  // Role: Redo the last undone tick change
  public boolean redo() {
    // Stage 1: Prepare state
    if (redoStack.isEmpty()) {
      return false;
    }
    int next = redoStack.pop();
    undoStack.push(tick.get());
    applyTick(next);
    refreshHistory();
    return true;
  }

  // Role: Clear undo and redo history
  public void clearTickHistory() {
    // Stage 1: Prepare state.
    undoStack.clear();
    redoStack.clear();
    refreshHistory();
  }

  // Role: Report whether undo is available
  public boolean canUndo() {
    // Stage 1: Prepare state.
    return canUndo.get();
  }

  // Role: Expose can undo as an observable property
  public BooleanProperty canUndoProperty() {
    // Stage 1: Expose the observable property
    return canUndo;
  }

  // Role: Report whether redo is available
  public boolean canRedo() {
    // Stage 1: Prepare state
    return canRedo.get();
  }

  // Role: Expose can redo as an observable property
  public BooleanProperty canRedoProperty() {
    // Stage 1: Expose the observable property
    return canRedo;
  }

  // Role: Reset the current tick
  public void resetTick() {
    // Stage 1: Prepare state
    clearTickHistory();
    tick.set(0);
    setRunning(false);
    refreshTickViews();
    notifyChangeListeners(SimulationChange.RESET);
  }

  // Role: Apply a tick through history
  public void applyTick(int value) {
    // Stage 1: Prepare state
    tick.set(clampTick(value));
  }

  // Role: Apply a tick and record history
  private void applyTickWithHistory(int value) {
    // Stage 1: Clamp the requested tick
    int current = tick.get();
    int target = clampTick(value);
    if (target == current) {
      return;
    }
    undoStack.push(current);
    redoStack.clear();
    applyTick(target);
    refreshHistory();
  }

  // Role: Refresh undo and redo flags
  private void refreshHistory() {
    // Stage 1: Prepare state.
    canUndo.set(!undoStack.isEmpty());
    canRedo.set(!redoStack.isEmpty());
  }

  // Role: Check whether a PID already exists
  private boolean hasPid(String pid) {
    // Stage 1: Prepare state.
    return processes.stream().anyMatch(process -> process.getPid().equals(pid));
  }

  // Role: Replace the workload with the supplied processes
  private void setProcesses(ProcessControlBlock... values) {
    // Stage 1: Store the supplied value
    processes.setAll(values);
  }

  // Role: Recompute the simulation after a model change
  private void recompute() {
    // Stage 1: Build config from state
    if (result == null && initializing && processes.isEmpty()) {
      return;
    }
    SimulationConfig config = new SimulationConfig(getAlgorithm(), getQuantum(), getContextSwitch(),
        getAgingDivisor());
    Scheduler scheduler = getAlgorithm() == Algorithm.ACS
        ? new AdaptiveContainerScheduler(config)
        : new PreemptiveSJF(config);
    result = scheduler.simulate(new ArrayList<>(processes));

    // Stage 2: Run the selected scheduler
    views.updateStatic(result, maxTick.get());
    texts.updateMetrics(this);
    refreshTickViews();
    if (!initializing) {
      clearTickHistory();
      notifyChangeListeners(SimulationChange.CONFIG);
    }
  }

  // Role: Refresh views that depend on the current tick
  private void refreshTickViews() {
    // Stage 1: Prepare state.
    texts.update(this);
    views.updateTick(this);
  }

  // Role: Expose algorithm as an observable property
  public ObjectProperty<Algorithm> algorithmProperty() {
    // Stage 1: Expose the observable property.
    return algorithm;
  }

  // Role: Return algorithm
  public Algorithm getAlgorithm() {
    // Stage 1: Read the stored value.
    return algorithm.get();
  }

  // Role: Store algorithm
  public void setAlgorithm(Algorithm value) {
    // Stage 1: Store the supplied value.
    algorithm.set(value);
  }

  // Role: Expose quantum as an observable property
  public IntegerProperty quantumProperty() {
    // Stage 1: Expose the observable property
    return quantum;
  }

  // Role: Return quantum
  public int getQuantum() {
    // Stage 1: Read the stored value
    return quantum.get();
  }

  // Role: Store quantum.
  public void setQuantum(int value) {
    // Stage 1: Store the supplied value
    quantum.set(Math.max(MIN_QUANTUM, Math.min(MAX_QUANTUM, value)));
  }

  // Role: Expose context switch as an observable property
  public IntegerProperty contextSwitchProperty() {
    // Stage 1: Expose the observable property.
    return contextSwitch;
  }

  // Role: Return context switch
  public int getContextSwitch() {
    // Stage 1: Read the stored value
    return contextSwitch.get();
  }

  // Role: Store context switch
  public void setContextSwitch(int value) {
    // Stage 1: Store the supplied value
    contextSwitch.set(Math.max(MIN_CONTEXT_SWITCH, Math.min(MAX_CONTEXT_SWITCH, value)));
  }

  // Role: Expose aging divisor as an observable property
  public IntegerProperty agingDivisorProperty() {
    // Stage 1: Expose the observable property
    return agingDivisor;
  }

  // Role: Return aging divisor
  public int getAgingDivisor() {
    // Stage 1: Read the stored value
    return agingDivisor.get();
  }

  // Role: Store aging divisor
  public void setAgingDivisor(int value) {
    // Stage 1: Store the supplied value.
    agingDivisor.set(Math.max(MIN_AGING_DIVISOR, Math.min(MAX_AGING_DIVISOR, value)));
  }

  // Role: Expose tick as an observable property
  public IntegerProperty tickProperty() {
    // Stage 1: Expose the observable property
    return tick;
  }

  // Role: Return tick
  public int getTick() {
    // Stage 1: Read the stored value
    return tick.get();
  }

  // Role: Store tick.
  public void setTick(int value) {
    // Stage 1: Store the supplied value
    applyTickWithHistory(value);
  }

  // Role: Clamp a tick into the valid range
  private int clampTick(int value) {
    // Stage 1: Prepare state.
    return Math.max(0, Math.min(Math.max(maxTick.get(), getTimelineSpan()), value));
  }

  // Role: Expose max tick as an observable property
  public IntegerProperty maxTickProperty() {
    // Stage 1: Expose the observable property
    return maxTick;
  }

  // Role: Return max tick
  public int getMaxTick() {
    // Stage 1: Read the stored value
    return maxTick.get();
  }

  // Role: Return timeline span
  public int getTimelineSpan() {
    // Stage 1: Read the stored value
    return views.timelineSpanProperty().get();
  }

  // Role: Expose timeline span as an observable property
  public IntegerProperty timelineSpanProperty() {
    // Stage 1: Expose the observable property
    return views.timelineSpanProperty();
  }

  // Role: Expose running as an observable property
  public BooleanProperty runningProperty() {
    // Stage 1: Expose the observable property
    return running;
  }

  // Role: Report whether running
  public boolean isRunning() {
    // Stage 1: Read the stored value
    return running.get();
  }

  // Role: Start or stop playback
  public void setRunning(boolean value) {
    // Stage 1: Store the supplied value
    running.set(value);
  }

  // Role: Expose preset as an observable property
  public ObjectProperty<Preset> presetProperty() {
    // Stage 1: Expose the observable property
    return preset;
  }

  // Role: Return preset
  public Preset getPreset() {
    // Stage 1: Read the stored value
    return preset.get();
  }

  // Role: Expose workload as an observable property
  public StringProperty workloadProperty() {
    // Stage 1: Expose the observable property
    return workload;
  }

  // Role: Return workload
  public String getWorkload() {
    // Stage 1: Read the stored value
    return workload.get();
  }

  // Role: Return result
  public SimulationResult getResult() {
    // Stage 1: Read the stored value
    return result;
  }

  // Role: Return processes
  public ObservableList<ProcessControlBlock> getProcesses() {
    // Stage 1: Read the stored value
    return processes;
  }

  // Role: Return timeline segments
  public ObservableList<TimelineSegment> getTimelineSegments() {
    // Stage 1: Read the stored value
    return views.timelineSegments();
  }

  // Role: Return telemetry rows
  public ObservableList<TelemetryRow> getTelemetryRows() {
    // Stage 1: Read the stored value
    return views.telemetryRows();
  }

  // Role: Return demotion rows
  public ObservableList<DemotionMatrixRow> getDemotionRows() {
    // Stage 1: Read the stored value
    return views.demotionRows();
  }

  // Role: Return ring slots
  public ObservableList<QueueEntry> getRingSlots() {
    // Stage 1: Read the stored value
    return views.ringSlots();
  }

  // Role: Return tier1 entries
  public ObservableList<QueueEntry> getTier1Entries() {
    // Stage 1: Read the stored value
    return views.tier1Entries();
  }

  // Role: Return tier2 entries
  public ObservableList<QueueEntry> getTier2Entries() {
    // Stage 1: Read the stored value.
    return views.tier2Entries();
  }

  // Role: Return heap entries
  public ObservableList<HeapEntry> getHeapEntries() {
    // Stage 1: Read the stored value
    return views.heapEntries();
  }

  // Role: Return pcb rows
  public ObservableList<PcbRow> getPcbRows() {
    // Stage 1: Read the stored value.
    return views.pcbRows();
  }

  // Role: Expose clock text as an observable property
  public StringProperty clockTextProperty() {
    // Stage 1: Expose the observable property
    return texts.clockTextProperty();
  }

  // Role: Expose shell clock text as an observable property
  public StringProperty shellClockTextProperty() {
    // Stage 1: Expose the observable property
    return texts.shellClockTextProperty();
  }

  // Role: Expose algorithm text as an observable property
  public StringProperty algorithmTextProperty() {
    // Stage 1: Expose the observable property
    return texts.algorithmTextProperty();
  }

  // Role: Expose param badge text as an observable property
  public StringProperty paramBadgeTextProperty() {
    // Stage 1: Expose the observable property
    return texts.paramBadgeTextProperty();
  }

  // Role: Expose formula text as an observable property
  public StringProperty formulaTextProperty() {
    // Stage 1: Expose the observable property
    return texts.formulaTextProperty();
  }

  // Role: Expose workload text as an observable property
  public StringProperty workloadTextProperty() {
    // Stage 1: Expose the observable property
    return texts.workloadTextProperty();
  }

  // Role: Expose max tick text as an observable property
  public StringProperty maxTickTextProperty() {
    // Stage 1: Expose the observable property
    return texts.maxTickTextProperty();
  }

  // Role: Expose throughput text as an observable property
  public StringProperty throughputTextProperty() {
    // Stage 1: Expose the observable property
    return texts.throughputTextProperty();
  }

  // Role: Expose avg turnaround text as an observable property
  public StringProperty avgTurnaroundTextProperty() {
    // Stage 1: Expose the observable property
    return texts.avgTurnaroundTextProperty();
  }

  // Role: Expose avg waiting text as an observable property
  public StringProperty avgWaitingTextProperty() {
    // Stage 1: Expose the observable property
    return texts.avgWaitingTextProperty();
  }

  // Role: Expose avg response text as an observable property
  public StringProperty avgResponseTextProperty() {
    // Stage 1: Expose the observable property
    return texts.avgResponseTextProperty();
  }

  // Role: Expose cs cost text as an observable property
  public StringProperty csCostTextProperty() {
    // Stage 1: Expose the observable property
    return texts.csCostTextProperty();
  }

  // Role: Expose cs cost detail text as an observable property
  public StringProperty csCostDetailTextProperty() {
    // Stage 1: Expose the observable property
    return texts.csCostDetailTextProperty();
  }

  // Role: Expose telemetry count text as an observable property
  public StringProperty telemetryCountTextProperty() {
    // Stage 1: Expose the observable property
    return texts.telemetryCountTextProperty();
  }

  // Role: Expose avg turnaround note text as an observable property
  public StringProperty avgTurnaroundNoteTextProperty() {
    // Stage 1: Expose the observable property
    return texts.avgTurnaroundNoteTextProperty();
  }

  // Role: Expose avg waiting note text as an observable property
  public StringProperty avgWaitingNoteTextProperty() {
    // Stage 1: Expose the observable property
    return texts.avgWaitingNoteTextProperty();
  }

  // Role: Expose avg response note text as an observable property
  public StringProperty avgResponseNoteTextProperty() {
    // Stage 1: Expose the observable property
    return texts.avgResponseNoteTextProperty();
  }

  // Role: Expose active title text as an observable property
  public StringProperty activeTitleTextProperty() {
    // Stage 1: Expose the observable property
    return texts.activeTitleTextProperty();
  }

  // Role: Expose active status text as an observable property
  public StringProperty activeStatusTextProperty() {
    // Stage 1: Expose the observable property
    return texts.activeStatusTextProperty();
  }

  // Role: Expose active detail text as an observable property
  public StringProperty activeDetailTextProperty() {
    // Stage 1: Expose the observable property
    return texts.activeDetailTextProperty();
  }

  // Role: Expose cs remaining text as an observable property
  public StringProperty csRemainingTextProperty() {
    // Stage 1: Expose the observable property
    return texts.csRemainingTextProperty();
  }

  // Role: Expose tier1 summary text as an observable property
  public StringProperty tier1SummaryTextProperty() {
    // Stage 1: Expose the observable property
    return texts.tier1SummaryTextProperty();
  }

  // Role: Expose tier2 summary text as an observable property
  public StringProperty tier2SummaryTextProperty() {
    // Stage 1: Expose the observable property
    return texts.tier2SummaryTextProperty();
  }

  // Role: Expose demotion text as an observable property
  public StringProperty demotionTextProperty() {
    // Stage 1: Expose the observable property
    return texts.demotionTextProperty();
  }

  // Role: Expose execution lock text as an observable property
  public StringProperty executionLockTextProperty() {
    // Stage 1: Expose the observable property
    return texts.executionLockTextProperty();
  }

  // Role: Expose ring saturation text as an observable property
  public StringProperty ringSaturationTextProperty() {
    // Stage 1: Expose the observable property
    return texts.ringSaturationTextProperty();
  }

  // Role: Expose slice register text as an observable property
  public StringProperty sliceRegisterTextProperty() {
    // Stage 1: Expose the observable property
    return texts.sliceRegisterTextProperty();
  }

  // Role: Expose aging decay text as an observable property
  public StringProperty agingDecayTextProperty() {
    // Stage 1: Expose the observable property
    return texts.agingDecayTextProperty();
  }

  // Role: Expose ring head text as an observable property
  public StringProperty ringHeadTextProperty() {
    // Stage 1: Expose the observable property
    return texts.ringHeadTextProperty();
  }

  // Role: Expose ring tail text as an observable property
  public StringProperty ringTailTextProperty() {
    // Stage 1: Expose the observable property
    return texts.ringTailTextProperty();
  }

  // Role: Expose ring capacity text as an observable property
  public StringProperty ringCapacityTextProperty() {
    // Stage 1: Expose the observable property
    return texts.ringCapacityTextProperty();
  }

  // Role: Expose watchdog text as an observable property
  public StringProperty watchdogTextProperty() {
    // Stage 1: Expose the observable property
    return texts.watchdogTextProperty();
  }

  // Role: Expose next pop text as an observable property
  public StringProperty nextPopTextProperty() {
    // Stage 1: Expose the observable property
    return texts.nextPopTextProperty();
  }

  // Role: Expose next append text as an observable property
  public StringProperty nextAppendTextProperty() {
    // Stage 1: Expose the observable property
    return texts.nextAppendTextProperty();
  }

  // Role: Expose demotion processes text as an observable property
  public StringProperty demotionProcessesTextProperty() {
    // Stage 1: Expose the observable property
    return texts.demotionProcessesTextProperty();
  }

  // Role: Expose demotion reason text as an observable property
  public StringProperty demotionReasonTextProperty() {
    // Stage 1: Expose the observable property
    return texts.demotionReasonTextProperty();
  }

  // Role: Expose heap formula text as an observable property
  public StringProperty heapFormulaTextProperty() {
    // Stage 1: Expose the observable property
    return texts.heapFormulaTextProperty();
  }

  // Role: Expose dispatch lock text as an observable property
  public StringProperty dispatchLockTextProperty() {
    // Stage 1: Expose the observable property
    return texts.dispatchLockTextProperty();
  }

  // Role: Expose optimal qtext as an observable property
  public StringProperty optimalQTextProperty() {
    // Stage 1: Expose the observable property
    return texts.optimalQTextProperty();
  }

  // Role: Expose selected qtext as an observable property
  public StringProperty selectedQTextProperty() {
    // Stage 1: Expose the observable property
    return texts.selectedQTextProperty();
  }
}
