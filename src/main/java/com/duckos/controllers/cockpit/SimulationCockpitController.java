package com.duckos.controllers.cockpit;

import com.duckos.controllers.SimulationViewController;
import com.duckos.enums.Algorithm;
import com.duckos.enums.Preset;
import com.duckos.data.QueueEntry;
import com.duckos.enums.SimulationChange;
import com.duckos.data.TelemetryRow;
import com.duckos.data.TimelineSegment;
import com.duckos.model.state.SimulationState;

import java.util.function.Consumer;

import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

// Role: Controls cockpit inputs, telemetry, and playback interactions

public class SimulationCockpitController implements SimulationViewController {

  private static final String ICON_PAUSE = "⏸";
  private static final String ICON_PLAY = "▶";
  private static final String TEXT_RUN = "RUN";
  private static final String TEXT_HALT = "HALT";
  private static final int SPEED_MIN = 1;
  private static final int SPEED_MAX = 8;
  private static final int SPEED_DEFAULT = 1;
  private static final int SPEED_STEP = 1;
  private static final String CSV_HEADER =
      "pid,type,arrival,burst,finish,wait,turnaround,response\n";
  private static final String STYLE_TRANSPORT_ACTIVE = "transport-active";
  private static final String STYLE_TRANSPORT_IDLE = "transport-idle";
  private static final String STYLE_TRANSPORT_REDO = "transport-redo";
  private static final String STYLE_WORKLOAD_SELECTED = "workload-selected";
  private static final String STYLE_WORKLOAD_IDLE = "workload-idle";
  private static final String STYLE_SEGMENT_SELECTED = "segment-selected";
  private static final String STYLE_SEGMENT_IDLE = "segment-idle";

  private final SimulationState state;
  private final Consumer<SimulationChange> changeListener = this::onSimulationChanged;
  private Runnable onShowConfig = () -> {};
  private Runnable onShowQueues = () -> {};
  private CockpitRenderer renderer;
  private CockpitPlayback playback;
  @FXML private Button algorithmAcsBtn;
  @FXML private Button algorithmSrtfBtn;
  @FXML private Label paramBadge;
  @FXML private Button editParamsBtn;
  @FXML private Button workloadTc1Btn;
  @FXML private Button workloadTc2Btn;
  @FXML private Button workloadCustomBtn;
  @FXML private Button btnPrev;
  @FXML private Button btnPlay;
  @FXML private Label playIcon;
  @FXML private Label playText;
  @FXML private Button btnNext;
  @FXML private Button btnReset;
  @FXML private Spinner<Integer> speedInput;
  @FXML private Label clockDisplay;
  @FXML private Label clockTotal;
  @FXML private Label throughputLabel;
  @FXML private StackPane ganttContainer;
  @FXML private HBox ganttBlocks;
  @FXML private HBox timeRuler;
  @FXML private HBox legendItems;
  @FXML private Region playhead;
  @FXML private Label activeCoreTitle;
  @FXML private Label activeCoreStatus;
  @FXML private Label activeCoreDetail;
  @FXML private Label csRemaining;
  @FXML private VBox tier1Items;
  @FXML private VBox tier2Items;
  @FXML private Label tier1Summary;
  @FXML private Label tier2Summary;
  @FXML private Label demotionText;
  @FXML private Label avgTurnaround;
  @FXML private Label avgWaiting;
  @FXML private Label avgResponse;
  @FXML private Label csCost;
  @FXML private Label csCostDetail;
  @FXML private Label telemetryCount;
  @FXML private Label avgTurnaroundNote;
  @FXML private Label avgWaitingNote;
  @FXML private Label avgResponseNote;
  @FXML private TableView<TelemetryRow> telemetryTable;
  @FXML private Canvas tradeoffCanvas;
  @FXML private Label optimalQLabel;
  @FXML private Label selectedQLabel;
  @FXML private Button exportBtn;
  @FXML private Button viewInternalsBtn;

  // Role: Initialize SimulationCockpitController
  public SimulationCockpitController() {
    // Stage 1: Prepare state
    this(SimulationState.getInstance());
  }

  // Role: Initialize SimulationCockpitController
  public SimulationCockpitController(final SimulationState state) {
    // Stage 1: Prepare state
    this.state = state;
  }

  // Role: Detach listeners and release view resources
  @Override
  public void dispose() {
    // Stage 1: Detach change listeners
    state.removeChangeListener(changeListener);
    if (playback != null) {
      playback.dispose();
    }
  }

  // Role: Store on show config
  public void setOnShowConfig(final Runnable callback) {
    onShowConfig = callback;
  }

  // Role: Store on show queues
  public void setOnShowQueues(final Runnable callback) {
    onShowQueues = callback;
  }

  // Role: Open the parameter editor
  @FXML
  private void editParameters() {
    // Stage 1: Prepare state
    onShowConfig.run();
  }

  // Role: Write telemetry rows to a CSV file
  @FXML
  private void exportTelemetry() {
    // Stage 1: Open the output file
    StringBuilder csv = new StringBuilder(CSV_HEADER);
    state
        .getTelemetryRows()
        .forEach(row ->
            csv.append(row.getPid())
                .append(',')
                .append(row.getType())
                .append(',')
                .append(row.getArrival())
                .append(',')
                .append(row.getBurst())
                .append(',')
                .append(row.getFinish())
                .append(',')
                .append(row.getWait())
                .append(',')
                .append(row.getTurnaround())
                .append(',')
                .append(row.getResponse())
                .append('\n'));
    ClipboardContent content = new ClipboardContent();
    content.putString(csv.toString());
    Clipboard.getSystemClipboard().setContent(content);
    exportBtn.setText("Copied");
  }

  // Role: Wire controls, bind listeners, and apply initial state
  @FXML
  private void initialize() {
    // Stage 1: Wire controls and listeners
    state.addChangeListener(changeListener);

    // Stage 2: Apply initial model state
    clockDisplay.textProperty().bind(state.clockTextProperty());
    clockTotal.textProperty().bind(state.maxTickTextProperty());
    throughputLabel.textProperty().bind(state.throughputTextProperty());
    paramBadge.textProperty().bind(state.paramBadgeTextProperty());
    activeCoreTitle.textProperty().bind(state.activeTitleTextProperty());
    activeCoreStatus.textProperty().bind(state.activeStatusTextProperty());
    activeCoreDetail.textProperty().bind(state.activeDetailTextProperty());
    csRemaining.textProperty().bind(state.csRemainingTextProperty());
    tier1Summary.textProperty().bind(state.tier1SummaryTextProperty());
    tier2Summary.textProperty().bind(state.tier2SummaryTextProperty());
    demotionText.textProperty().bind(state.demotionTextProperty());
    avgTurnaround.textProperty().bind(state.avgTurnaroundTextProperty());
    avgWaiting.textProperty().bind(state.avgWaitingTextProperty());
    avgResponse.textProperty().bind(state.avgResponseTextProperty());
    csCost.textProperty().bind(state.csCostTextProperty());
    csCostDetail.textProperty().bind(state.csCostDetailTextProperty());
    telemetryCount.textProperty().bind(state.telemetryCountTextProperty());
    avgTurnaroundNote.textProperty().bind(state.avgTurnaroundNoteTextProperty());
    avgWaitingNote.textProperty().bind(state.avgWaitingNoteTextProperty());
    avgResponseNote.textProperty().bind(state.avgResponseNoteTextProperty());
    optimalQLabel.textProperty().bind(state.optimalQTextProperty());
    selectedQLabel.textProperty().bind(state.selectedQTextProperty());
    telemetryTable.setItems(state.getTelemetryRows());

    // Stage 2: Apply initial model state
    renderer = new CockpitRenderer(state);
    speedInput.setValueFactory(
        new SpinnerValueFactory.IntegerSpinnerValueFactory(
            SPEED_MIN, SPEED_MAX, SPEED_DEFAULT, SPEED_STEP));
    playback =
        new CockpitPlayback(
            state, speedInput, playhead, ganttContainer, tier1Items, tier2Items, renderer);

    state
        .runningProperty()
        .addListener((obs, oldValue, running) -> {
          playback.setRunning(running);
          updateTransportButtons();
        });

    ListChangeListener<TimelineSegment> timelineListener =
        change -> {
          renderer.renderTimeline(ganttBlocks, ganttContainer, playhead);
          renderer.renderRuler(timeRuler, ganttContainer);
        };
    state.getTimelineSegments().addListener(timelineListener);
    state
        .timelineSpanProperty()
        .addListener((obs, oldValue, newValue) -> {
          renderer.renderTimeline(ganttBlocks, ganttContainer, playhead);
          renderer.renderRuler(timeRuler, ganttContainer);
        });

    state
        .getTier1Entries()
        .addListener(
            (ListChangeListener<QueueEntry>)
                change -> renderer.renderQueueCards(tier1Items, tier2Items));
    state
        .getTier2Entries()
        .addListener(
            (ListChangeListener<QueueEntry>)
                change -> renderer.renderQueueCards(tier1Items, tier2Items));

    ChangeListener<Number> resizeListener =
        (obs, oldValue, newValue) -> {
          renderer.renderTimeline(ganttBlocks, ganttContainer, playhead);
          renderer.renderRuler(timeRuler, ganttContainer);
          renderer.drawTradeoffChart(tradeoffCanvas);
        };
    ganttContainer.widthProperty().addListener(resizeListener);
    tradeoffCanvas.widthProperty().addListener(resizeListener);
    tradeoffCanvas.heightProperty().addListener(resizeListener);

    state
        .tickProperty()
        .addListener((obs, oldValue, newValue) ->
            playback.animateTick(oldValue.intValue(), newValue.intValue()));
    state.canUndoProperty().addListener((obs, oldValue, newValue) -> updateTransportButtons());
    state.canRedoProperty().addListener((obs, oldValue, newValue) -> updateTransportButtons());

    updateAlgorithmButtons();
    updateWorkloadButtons();
    updateTransportButtons();
    renderer.renderTimeline(ganttBlocks, ganttContainer, playhead);
    renderer.renderRuler(timeRuler, ganttContainer);
    renderer.renderLegend(legendItems);
    renderer.renderQueueCards(tier1Items, tier2Items);
    renderer.drawTradeoffChart(tradeoffCanvas);
    renderer.updatePlayhead(playhead, ganttContainer);
  }

  // Role: Toggle play and pause state
  @FXML
  private void playPause() {
    // Stage 1: Prepare state
    state.setRunning(!state.isRunning());
    updateTransportButtons();
  }

  // Role: Move one tick forward
  @FXML
  private void redoStep() {
    // Stage 1: Prepare state
    state.stepForward();
  }

  // Role: Reset state to defaults
  @FXML
  private void resetSimulation() {
    // Stage 1: Prepare state
    state.resetTick();
    updateTransportButtons();
  }

  // Role: Select the active-workload preset
  @FXML
  private void selectActive() {
    // Stage 1: Prepare state
    state.applyPreset(Preset.ACTIVE);
    updateWorkloadButtons();
  }

  // Role: Select the baseline preset
  @FXML
  private void selectBaseline() {
    // Stage 1: Prepare state
    state.applyPreset(Preset.BASELINE);
    updateWorkloadButtons();
  }

  // Role: Select the custom preset
  @FXML
  private void selectCustom() {
    // Stage 1: Prepare state
    onShowConfig.run();
  }

  // Role: Select the ACS algorithm
  @FXML
  private void toggleAcs() {
    // Stage 1: Prepare state
    state.setAlgorithm(Algorithm.ACS);
  }

  // Role: Select the SJF algorithm
  @FXML
  private void toggleSrtf() {
    // Stage 1: Prepare state
    state.setAlgorithm(Algorithm.SJF);
  }

  // Role: Move one tick backward
  @FXML
  private void undoStep() {
    // Stage 1: Prepare state
    state.undo();
  }

  // Role: Open the queue-architecture view
  @FXML
  private void viewInternals() {
    // Stage 1: Prepare state
    onShowQueues.run();
  }

  // Role: Refresh the view after a model change
  private void onSimulationChanged(final SimulationChange change) {
    // Stage 1: Ignore unrelated changes
    switch (change) {
      case CONFIG -> {
        playback.stopTickAnimations();
        updateAlgorithmButtons();
        updateWorkloadButtons();
        renderer.renderTimeline(ganttBlocks, ganttContainer, playhead);
        renderer.renderRuler(timeRuler, ganttContainer);
        renderer.renderLegend(legendItems);
        renderer.renderQueueCards(tier1Items, tier2Items);
        renderer.drawTradeoffChart(tradeoffCanvas);
        renderer.updatePlayhead(playhead, ganttContainer);
      }
      case TICK -> {
        renderer.renderRuler(timeRuler, ganttContainer);
        renderer.renderQueueCards(tier1Items, tier2Items);
      }
      case RESET -> {
        playback.stopTickAnimations();
        updateTransportButtons();
        renderer.renderRuler(timeRuler, ganttContainer);
        renderer.renderQueueCards(tier1Items, tier2Items);
        renderer.updatePlayhead(playhead, ganttContainer);
      }
    }
  }

  // Role: Apply selected styling to a button
  private void setSelected(final Button button, final boolean selected) {
    button.getStyleClass().removeAll(STYLE_WORKLOAD_SELECTED, STYLE_WORKLOAD_IDLE);
    button.getStyleClass().add(selected ? STYLE_WORKLOAD_SELECTED : STYLE_WORKLOAD_IDLE);
  }

  // Role: Sync algorithm button state with the model
  private void updateAlgorithmButtons() {
    // Stage 1: Read current state
    boolean acs = state.getAlgorithm() == Algorithm.ACS;
    algorithmAcsBtn.getStyleClass().removeAll(STYLE_SEGMENT_SELECTED, STYLE_SEGMENT_IDLE);
    algorithmSrtfBtn.getStyleClass().removeAll(STYLE_SEGMENT_SELECTED, STYLE_SEGMENT_IDLE);
    algorithmAcsBtn.getStyleClass().add(acs ? STYLE_SEGMENT_SELECTED : STYLE_SEGMENT_IDLE);
    algorithmSrtfBtn.getStyleClass().add(acs ? STYLE_SEGMENT_IDLE : STYLE_SEGMENT_SELECTED);
  }

  // Role: Sync playback button state with the model
  private void updateTransportButtons() {
    // Stage 1: Read current state
    boolean running = state.isRunning();
    playText.setText(running ? TEXT_RUN : TEXT_HALT);
    playIcon.setText(running ? ICON_PAUSE : ICON_PLAY);
    btnPlay.getStyleClass().removeAll(STYLE_TRANSPORT_ACTIVE, STYLE_TRANSPORT_IDLE);
    btnPlay.getStyleClass().add(running ? STYLE_TRANSPORT_ACTIVE : STYLE_TRANSPORT_IDLE);
    btnPrev.setDisable(!state.canUndo());
    btnNext.getStyleClass().remove(STYLE_TRANSPORT_REDO);
    if (state.canRedo()) {
      btnNext.getStyleClass().add(STYLE_TRANSPORT_REDO);
    }
  }

  // Role: Sync preset button state with the model
  private void updateWorkloadButtons() {
    // Stage 1: Read current state
    Preset preset = state.getPreset();
    setSelected(workloadTc1Btn, preset == Preset.BASELINE);
    setSelected(workloadTc2Btn, preset == Preset.ACTIVE);
    setSelected(workloadCustomBtn, preset == Preset.CUSTOM);
  }
}
