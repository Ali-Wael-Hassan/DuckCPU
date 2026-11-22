package com.duckos.model.state;

import com.duckos.model.Algorithm;
import com.duckos.model.DemotionMatrixRow;
import com.duckos.model.HeapEntry;
import com.duckos.model.PcbRow;
import com.duckos.model.Preset;
import com.duckos.model.ProcessControlBlock;
import com.duckos.model.ProcessType;
import com.duckos.model.QueueEntry;
import com.duckos.model.SimulationChange;
import com.duckos.model.SimulationConfig;
import com.duckos.model.SimulationResult;
import com.duckos.model.TelemetryRow;
import com.duckos.model.TimelineSegment;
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

/**
 * Singleton in-memory source of truth. The config page owns the canonical
 * process list; both
 * schedulers derive a full per-tick simulation from it and every view renders a
 * different projection
 * of that single result. Views observe the model through their controllers.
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
  private static final String CUSTOM_WORKLOAD = "Custom Workload";
  private static final Random RANDOM = new Random();
  private static final SimulationState INSTANCE = new SimulationState();

  public static SimulationState getInstance() {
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

  private SimulationState() {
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

  public void addChangeListener(Consumer<SimulationChange> listener) {
    changeListeners.remove(listener);
    changeListeners.add(listener);
  }

  public void removeChangeListener(Consumer<SimulationChange> listener) {
    changeListeners.remove(listener);
  }

  private void notifyChangeListeners(SimulationChange change) {
    for (Consumer<SimulationChange> listener : List.copyOf(changeListeners)) {
      listener.accept(change);
    }
  }

  public void resetDefaults() {
    algorithm.set(Algorithm.ACS);
    quantum.set(DEFAULT_QUANTUM);
    contextSwitch.set(DEFAULT_CONTEXT_SWITCH);
    agingDivisor.set(DEFAULT_AGING_DIVISOR);
    applyTick(DEFAULT_TICK);
    setRunning(false);
    preset.set(Preset.ACTIVE);
    workload.set(DEFAULT_WORKLOAD);
    setProcesses(
        new ProcessControlBlock("P1", 0, 8, 4, ProcessType.CPU_BOUND),
        new ProcessControlBlock("P2", 1, 4, 2, ProcessType.INTERACTIVE),
        new ProcessControlBlock("P3", 2, 2, 3, ProcessType.BATCH));
    recompute();
  }

  public void applyPreset(Preset value) {
    preset.set(value);
    switch (value) {
      case BASELINE -> {
        quantum.set(DEFAULT_QUANTUM);
        contextSwitch.set(MIN_CONTEXT_SWITCH);
        agingDivisor.set(DEFAULT_AGING_DIVISOR);
        workload.set("TC-01 (CS=0)");
      }
      case ACTIVE -> {
        quantum.set(DEFAULT_QUANTUM);
        contextSwitch.set(DEFAULT_CONTEXT_SWITCH);
        agingDivisor.set(DEFAULT_AGING_DIVISOR);
        workload.set(DEFAULT_WORKLOAD);
      }
      case CUSTOM -> workload.set(CUSTOM_WORKLOAD);
    }
    recompute();
  }

  /** Mark config as user-defined without overwriting numeric values. */
  public void markCustom() {
    preset.set(Preset.CUSTOM);
    workload.set(CUSTOM_WORKLOAD);
    recompute();
  }

  public void randomizeWorkload() {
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

  public void addProcess() {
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

  public void removeProcess(ProcessControlBlock process) {
    if (processes.size() > 1) {
      processes.remove(process);
      markCustom();
    }
  }

  public void advanceTick() {
    int current = tick.get();
    int limit = Math.max(maxTick.get(), timelineSpanProperty().get());
    if (current < limit) {
      applyTickWithHistory(current + 1);
    } else {
      setRunning(false);
    }
  }

  public void stepBack() {
    undo();
  }

  public void stepForward() {
    if (!redo()) {
      advanceTick();
    }
  }

  public boolean undo() {
    if (undoStack.isEmpty()) {
      return false;
    }
    int previous = undoStack.pop();
    redoStack.push(tick.get());
    applyTick(previous);
    refreshHistory();
    return true;
  }

  public boolean redo() {
    if (redoStack.isEmpty()) {
      return false;
    }
    int next = redoStack.pop();
    undoStack.push(tick.get());
    applyTick(next);
    refreshHistory();
    return true;
  }

  public void clearTickHistory() {
    undoStack.clear();
    redoStack.clear();
    refreshHistory();
  }

  public boolean canUndo() {
    return canUndo.get();
  }

  public BooleanProperty canUndoProperty() {
    return canUndo;
  }

  public boolean canRedo() {
    return canRedo.get();
  }

  public BooleanProperty canRedoProperty() {
    return canRedo;
  }

  public void resetTick() {
    clearTickHistory();
    tick.set(0);
    setRunning(false);
    refreshTickViews();
    notifyChangeListeners(SimulationChange.RESET);
  }

  public void applyTick(int value) {
    tick.set(clampTick(value));
  }

  private void applyTickWithHistory(int value) {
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

  private void refreshHistory() {
    canUndo.set(!undoStack.isEmpty());
    canRedo.set(!redoStack.isEmpty());
  }

  private boolean hasPid(String pid) {
    return processes.stream().anyMatch(process -> process.getPid().equals(pid));
  }

  private void setProcesses(ProcessControlBlock... values) {
    processes.setAll(values);
  }

  private void recompute() {
    if (result == null && initializing && processes.isEmpty()) {
      return;
    }
    SimulationConfig config = new SimulationConfig(getAlgorithm(), getQuantum(), getContextSwitch(),
        getAgingDivisor());
    Scheduler scheduler = getAlgorithm() == Algorithm.ACS
        ? new AdaptiveContainerScheduler(config)
        : new PreemptiveSJF(config);
    result = scheduler.simulate(new ArrayList<>(processes));

    views.updateStatic(result, maxTick.get());
    texts.updateMetrics(this);
    refreshTickViews();
    if (!initializing) {
      clearTickHistory();
      notifyChangeListeners(SimulationChange.CONFIG);
    }
  }

  private void refreshTickViews() {
    texts.update(this);
    views.updateTick(this);
  }

  public ObjectProperty<Algorithm> algorithmProperty() {
    return algorithm;
  }

  public Algorithm getAlgorithm() {
    return algorithm.get();
  }

  public void setAlgorithm(Algorithm value) {
    algorithm.set(value);
  }

  public IntegerProperty quantumProperty() {
    return quantum;
  }

  public int getQuantum() {
    return quantum.get();
  }

  public void setQuantum(int value) {
    quantum.set(Math.max(MIN_QUANTUM, Math.min(MAX_QUANTUM, value)));
  }

  public IntegerProperty contextSwitchProperty() {
    return contextSwitch;
  }

  public int getContextSwitch() {
    return contextSwitch.get();
  }

  public void setContextSwitch(int value) {
    contextSwitch.set(Math.max(MIN_CONTEXT_SWITCH, Math.min(MAX_CONTEXT_SWITCH, value)));
  }

  public IntegerProperty agingDivisorProperty() {
    return agingDivisor;
  }

  public int getAgingDivisor() {
    return agingDivisor.get();
  }

  public void setAgingDivisor(int value) {
    agingDivisor.set(Math.max(MIN_AGING_DIVISOR, Math.min(MAX_AGING_DIVISOR, value)));
  }

  public IntegerProperty tickProperty() {
    return tick;
  }

  public int getTick() {
    return tick.get();
  }

  public void setTick(int value) {
    applyTickWithHistory(value);
  }

  private int clampTick(int value) {
    return Math.max(0, Math.min(Math.max(maxTick.get(), getTimelineSpan()), value));
  }

  public IntegerProperty maxTickProperty() {
    return maxTick;
  }

  public int getMaxTick() {
    return maxTick.get();
  }

  public int getTimelineSpan() {
    return views.timelineSpanProperty().get();
  }

  public IntegerProperty timelineSpanProperty() {
    return views.timelineSpanProperty();
  }

  public BooleanProperty runningProperty() {
    return running;
  }

  public boolean isRunning() {
    return running.get();
  }

  public void setRunning(boolean value) {
    running.set(value);
  }

  public ObjectProperty<Preset> presetProperty() {
    return preset;
  }

  public Preset getPreset() {
    return preset.get();
  }

  public StringProperty workloadProperty() {
    return workload;
  }

  public String getWorkload() {
    return workload.get();
  }

  public SimulationResult getResult() {
    return result;
  }

  public ObservableList<ProcessControlBlock> getProcesses() {
    return processes;
  }

  public ObservableList<TimelineSegment> getTimelineSegments() {
    return views.timelineSegments();
  }

  public ObservableList<TelemetryRow> getTelemetryRows() {
    return views.telemetryRows();
  }

  public ObservableList<DemotionMatrixRow> getDemotionRows() {
    return views.demotionRows();
  }

  public ObservableList<QueueEntry> getRingSlots() {
    return views.ringSlots();
  }

  public ObservableList<QueueEntry> getTier1Entries() {
    return views.tier1Entries();
  }

  public ObservableList<QueueEntry> getTier2Entries() {
    return views.tier2Entries();
  }

  public ObservableList<HeapEntry> getHeapEntries() {
    return views.heapEntries();
  }

  public ObservableList<PcbRow> getPcbRows() {
    return views.pcbRows();
  }

  public StringProperty clockTextProperty() {
    return texts.clockTextProperty();
  }

  public StringProperty shellClockTextProperty() {
    return texts.shellClockTextProperty();
  }

  public StringProperty algorithmTextProperty() {
    return texts.algorithmTextProperty();
  }

  public StringProperty paramBadgeTextProperty() {
    return texts.paramBadgeTextProperty();
  }

  public StringProperty formulaTextProperty() {
    return texts.formulaTextProperty();
  }

  public StringProperty workloadTextProperty() {
    return texts.workloadTextProperty();
  }

  public StringProperty maxTickTextProperty() {
    return texts.maxTickTextProperty();
  }

  public StringProperty throughputTextProperty() {
    return texts.throughputTextProperty();
  }

  public StringProperty avgTurnaroundTextProperty() {
    return texts.avgTurnaroundTextProperty();
  }

  public StringProperty avgWaitingTextProperty() {
    return texts.avgWaitingTextProperty();
  }

  public StringProperty avgResponseTextProperty() {
    return texts.avgResponseTextProperty();
  }

  public StringProperty csCostTextProperty() {
    return texts.csCostTextProperty();
  }

  public StringProperty csCostDetailTextProperty() {
    return texts.csCostDetailTextProperty();
  }

  public StringProperty telemetryCountTextProperty() {
    return texts.telemetryCountTextProperty();
  }

  public StringProperty avgTurnaroundNoteTextProperty() {
    return texts.avgTurnaroundNoteTextProperty();
  }

  public StringProperty avgWaitingNoteTextProperty() {
    return texts.avgWaitingNoteTextProperty();
  }

  public StringProperty avgResponseNoteTextProperty() {
    return texts.avgResponseNoteTextProperty();
  }

  public StringProperty activeTitleTextProperty() {
    return texts.activeTitleTextProperty();
  }

  public StringProperty activeStatusTextProperty() {
    return texts.activeStatusTextProperty();
  }

  public StringProperty activeDetailTextProperty() {
    return texts.activeDetailTextProperty();
  }

  public StringProperty csRemainingTextProperty() {
    return texts.csRemainingTextProperty();
  }

  public StringProperty tier1SummaryTextProperty() {
    return texts.tier1SummaryTextProperty();
  }

  public StringProperty tier2SummaryTextProperty() {
    return texts.tier2SummaryTextProperty();
  }

  public StringProperty demotionTextProperty() {
    return texts.demotionTextProperty();
  }

  public StringProperty executionLockTextProperty() {
    return texts.executionLockTextProperty();
  }

  public StringProperty ringSaturationTextProperty() {
    return texts.ringSaturationTextProperty();
  }

  public StringProperty sliceRegisterTextProperty() {
    return texts.sliceRegisterTextProperty();
  }

  public StringProperty agingDecayTextProperty() {
    return texts.agingDecayTextProperty();
  }

  public StringProperty ringHeadTextProperty() {
    return texts.ringHeadTextProperty();
  }

  public StringProperty ringTailTextProperty() {
    return texts.ringTailTextProperty();
  }

  public StringProperty ringCapacityTextProperty() {
    return texts.ringCapacityTextProperty();
  }

  public StringProperty watchdogTextProperty() {
    return texts.watchdogTextProperty();
  }

  public StringProperty nextPopTextProperty() {
    return texts.nextPopTextProperty();
  }

  public StringProperty nextAppendTextProperty() {
    return texts.nextAppendTextProperty();
  }

  public StringProperty demotionProcessesTextProperty() {
    return texts.demotionProcessesTextProperty();
  }

  public StringProperty demotionReasonTextProperty() {
    return texts.demotionReasonTextProperty();
  }

  public StringProperty heapFormulaTextProperty() {
    return texts.heapFormulaTextProperty();
  }

  public StringProperty dispatchLockTextProperty() {
    return texts.dispatchLockTextProperty();
  }

  public StringProperty optimalQTextProperty() {
    return texts.optimalQTextProperty();
  }

  public StringProperty selectedQTextProperty() {
    return texts.selectedQTextProperty();
  }
}
