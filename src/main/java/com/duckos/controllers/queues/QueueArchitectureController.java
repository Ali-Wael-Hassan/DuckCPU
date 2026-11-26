package com.duckos.controllers.queues;

import com.duckos.controllers.SimulationViewController;

import com.duckos.data.DemotionMatrixRow;
import com.duckos.data.HeapEntry;
import com.duckos.data.PcbRow;
import com.duckos.data.QueueEntry;
import com.duckos.enums.SimulationChange;
import com.duckos.model.state.SimulationState;

import java.util.function.Consumer;

import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

// Role: Displays queue, heap, PCB, and demotion internals

public class QueueArchitectureController implements SimulationViewController {

  private final SimulationState state;
  private final Consumer<SimulationChange> changeListener = this::onSimulationChanged;
  private Runnable onBack = () -> {};

  @FXML private Button backBtn;
  @FXML private Label algorithmModeLabel;
  @FXML private Label cycleLabel;
  @FXML private Label activeLockLabel;
  @FXML private Label t1SaturationLabel;
  @FXML private Label sliceRegisterLabel;
  @FXML private Label agingDecayLabel;
  @FXML private HBox ringSlots;
  @FXML private Label ringHeadLabel;
  @FXML private Label ringTailLabel;
  @FXML private Label ringCapacityLabel;
  @FXML private Label watchdogLabel;
  @FXML private Label nextPopLabel;
  @FXML private Label nextAppendLabel;
  @FXML private Label demotionProcessesLabel;
  @FXML private Label demotionReasonLabel;
  @FXML private VBox heapEntries;
  @FXML private Label heapFormulaLabel;
  @FXML private Label dispatchLockLabel;
  @FXML private TableView<PcbRow> pcbTable;
  @FXML private TableColumn<PcbRow, String> pcbPidCol;
  @FXML private TableColumn<PcbRow, String> pcbStateCol;
  @FXML private TableColumn<PcbRow, String> pcbPcCol;
  @FXML private TableColumn<PcbRow, String> pcbSpCol;
  @FXML private TableColumn<PcbRow, Number> pcbPriorityCol;
  @FXML private TableColumn<PcbRow, Number> pcbWaitCol;
  @FXML private TableView<DemotionMatrixRow> demotionTable;
  @FXML private TableColumn<DemotionMatrixRow, Number> matrixTickCol;
  @FXML private TableColumn<DemotionMatrixRow, String> matrixRunningCol;
  @FXML private TableColumn<DemotionMatrixRow, String> matrixTier1Col;
  @FXML private TableColumn<DemotionMatrixRow, String> matrixTier2Col;
  @FXML private TableColumn<DemotionMatrixRow, String> matrixDemotedCol;
  @FXML private TableColumn<DemotionMatrixRow, String> matrixAgingCol;
  @FXML private TableColumn<DemotionMatrixRow, String> matrixDecisionCol;

  // Role: Initialize QueueArchitectureController
  public QueueArchitectureController() {
    // Stage 1: Prepare state
    this(SimulationState.getInstance());
  }

  // Role: Initialize QueueArchitectureController
  public QueueArchitectureController(SimulationState state) {
    // Stage 1: Prepare state
    this.state = state;
  }

  // Role: Register the back callback
  public void setOnBack(Runnable callback) {
    this.onBack = callback;
  }

  // Role: Wire controls, bind listeners, and apply initial state
  @FXML
  private void initialize() {
    // Stage 1: Wire controls and listeners
    state.addChangeListener(changeListener);

    // Stage 2: Apply initial model state
    algorithmModeLabel.textProperty().bind(state.algorithmTextProperty());
    cycleLabel.textProperty().bind(state.clockTextProperty());
    activeLockLabel.textProperty().bind(state.executionLockTextProperty());
    t1SaturationLabel.textProperty().bind(state.ringSaturationTextProperty());
    sliceRegisterLabel.textProperty().bind(state.sliceRegisterTextProperty());
    agingDecayLabel.textProperty().bind(state.agingDecayTextProperty());
    ringHeadLabel.textProperty().bind(state.ringHeadTextProperty());
    ringTailLabel.textProperty().bind(state.ringTailTextProperty());
    ringCapacityLabel.textProperty().bind(state.ringCapacityTextProperty());
    watchdogLabel.textProperty().bind(state.watchdogTextProperty());
    nextPopLabel.textProperty().bind(state.nextPopTextProperty());
    nextAppendLabel.textProperty().bind(state.nextAppendTextProperty());
    demotionProcessesLabel.textProperty().bind(state.demotionProcessesTextProperty());
    demotionReasonLabel.textProperty().bind(state.demotionReasonTextProperty());
    heapFormulaLabel.textProperty().bind(state.heapFormulaTextProperty());
    dispatchLockLabel.textProperty().bind(state.dispatchLockTextProperty());

    // Stage 2: Apply initial model state
    configurePcbTable();
    configureMatrixTable();
    demotionTable.setItems(state.getDemotionRows());

    state.getRingSlots().addListener((ListChangeListener<QueueEntry>) change -> renderRing());
    state.getHeapEntries().addListener((ListChangeListener<HeapEntry>) change -> renderHeap());
    state.tickProperty().addListener((obs, oldValue, newValue) -> highlightCurrentTick());

    renderRing();
    renderHeap();
    highlightCurrentTick();
  }

  // Role: Configure the PCB table columns
  private void configurePcbTable() {
    // Stage 1: Create columns
    pcbPidCol.setCellValueFactory(new PropertyValueFactory<>("pid"));
    pcbStateCol.setCellValueFactory(new PropertyValueFactory<>("state"));
    pcbPcCol.setCellValueFactory(new PropertyValueFactory<>("programCounter"));
    pcbSpCol.setCellValueFactory(new PropertyValueFactory<>("stackPointer"));
    pcbPriorityCol.setCellValueFactory(new PropertyValueFactory<>("effectivePriority"));
    pcbWaitCol.setCellValueFactory(new PropertyValueFactory<>("waitTicks"));
    pcbTable.setItems(state.getPcbRows());
  }

  // Role: Configure the demotion matrix columns
  private void configureMatrixTable() {
    // Stage 1: Create columns
    matrixTickCol.setCellValueFactory(new PropertyValueFactory<>("tick"));
    matrixRunningCol.setCellValueFactory(new PropertyValueFactory<>("running"));
    matrixTier1Col.setCellValueFactory(new PropertyValueFactory<>("tier1Queue"));
    matrixTier2Col.setCellValueFactory(new PropertyValueFactory<>("tier2Queue"));
    matrixDemotedCol.setCellValueFactory(new PropertyValueFactory<>("demoted"));
    matrixAgingCol.setCellValueFactory(new PropertyValueFactory<>("aging"));
    matrixDecisionCol.setCellValueFactory(new PropertyValueFactory<>("decision"));
    demotionTable.setRowFactory(table ->
        new TableRow<>() {
          @Override
          protected void updateItem(DemotionMatrixRow item, boolean empty) {
            super.updateItem(item, empty);
            getStyleClass().remove("matrix-current");
            if (!empty && item != null && item.getTick() == state.getTick()) {
              getStyleClass().add("matrix-current");
            }
          }
        });
  }

  // Role: Highlight the row for the current tick
  private void highlightCurrentTick() {
    // Stage 1: Prepare state
    demotionTable.refresh();
  }

  // Role: Refresh the view after a model change
  private void onSimulationChanged(SimulationChange change) {
    // Stage 1: Ignore unrelated changes
    switch (change) {
      case CONFIG -> {
        renderRing();
        renderHeap();
        demotionTable.refresh();
        highlightCurrentTick();
      }
      case TICK -> highlightCurrentTick();
      case RESET -> {
        renderRing();
        renderHeap();
        highlightCurrentTick();
      }
    }
  }

  // Role: Detach listeners and release view resources
  @Override
  public void dispose() {
    // Stage 1: Detach change listeners
    state.removeChangeListener(changeListener);
  }

  // Role: Return to the cockpit
  @FXML
  private void goBack() {
    // Stage 1: Prepare state
    onBack.run();
  }

  // Role: Render the Tier 1 ring slots
  private void renderRing() {
    // Stage 1: Clear old slots
    if (ringSlots == null) {
      return;
    }
    ringSlots.getChildren().clear();
    for (int index = 0; index < state.getRingSlots().size(); index++) {
      QueueEntry entry = state.getRingSlots().get(index);
      VBox slot = new VBox(4);
      slot.getStyleClass().add("ring-slot");
      if (!"Ø".equals(entry.getPid())) {
        slot.getStyleClass().add("ring-slot-filled");
      }

      Label badge =
          new Label(
              entry.getBadge().equals("Head")
                  ? "Head"
                  : entry.getBadge().equals("Ready") && index == state.getProcesses().size() - 1
                      ? "Tail"
                      : "-");
      badge.getStyleClass().add("ring-slot-badge");
      Label pid = new Label(entry.getPid());
      pid.getStyleClass().addAll("ring-slot-pid", "text-" + entry.getColorKey().toLowerCase());
      Label address = new Label("[" + index + "]");
      address.getStyleClass().add("ring-slot-address");
      slot.getChildren().addAll(badge, pid, address);
      ringSlots.getChildren().add(slot);
    }
  }

  // Role: Render the Tier 2 heap cards
  private void renderHeap() {
    // Stage 1: Clear old nodes
    if (heapEntries == null) {
      return;
    }
    heapEntries.getChildren().clear();
    for (HeapEntry entry : state.getHeapEntries()) {
      VBox card = new VBox(6);
      card.getStyleClass().add("heap-card");
      if (entry.getRole().contains("Root")) {
        card.getStyleClass().add("heap-card-root");
      }

      HBox header = new HBox(8);
      header.setAlignment(Pos.CENTER_LEFT);
      Label role = new Label(entry.getRole());
      role.getStyleClass().add("heap-role");
      Label pid = new Label("Process " + entry.getPid());
      pid.getStyleClass().addAll("heap-pid", "text-" + entry.getColorKey().toLowerCase());
      Label effective = new Label("Eff Prio: " + entry.getEffectivePriority() + ".0");
      effective.getStyleClass().add("heap-effective");
      HBox footer = new HBox(12);
      Label wait = new Label("Wait: " + entry.getWait() + " Ticks");
      Label base = new Label("Base: " + entry.getBasePriority() + ".0");
      wait.getStyleClass().add("heap-meta");
      base.getStyleClass().add("heap-meta");
      footer.getChildren().addAll(wait, base);
      header.getChildren().addAll(role, effective);
      card.getChildren().addAll(header, pid, footer);
      heapEntries.getChildren().add(card);
    }
  }
}
