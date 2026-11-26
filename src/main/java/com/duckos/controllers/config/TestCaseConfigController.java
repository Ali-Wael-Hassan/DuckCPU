package com.duckos.controllers.config;

import com.duckos.controllers.SimulationViewController;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.duckos.enums.Preset;
import com.duckos.data.ProcessControlBlock;
import com.duckos.enums.ProcessType;
import com.duckos.enums.SimulationChange;
import com.duckos.model.state.SimulationState;
import com.duckos.theme.ThemeManager;

import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.ComboBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.converter.IntegerStringConverter;

// Role: Edits workload and scheduler parameters through the test-case form

public class TestCaseConfigController implements SimulationViewController {

  private final SimulationState state;
  private final Consumer<SimulationChange> changeListener = this::onSimulationChanged;
  private Runnable onApply = () -> {};
  private boolean syncingInputs;

  @FXML private Button resetDefaultsBtn;
  @FXML private Button randomizeBtn;
  @FXML private Button applyLaunchBtn;
  @FXML private javafx.scene.layout.VBox presetBaselineBtn;
  @FXML private javafx.scene.layout.VBox presetActiveBtn;
  @FXML private javafx.scene.layout.VBox presetCustomBtn;
  @FXML private javafx.scene.control.TextField inputQuantum;
  @FXML private javafx.scene.control.TextField inputContextSwitch;
  @FXML private javafx.scene.control.TextField inputAging;
  @FXML private Label agingFormulaPreview;
  @FXML private TableView<ProcessControlBlock> processTable;
  @FXML private TableColumn<ProcessControlBlock, String> pidCol;
  @FXML private TableColumn<ProcessControlBlock, String> queueCol;
  @FXML private TableColumn<ProcessControlBlock, ProcessType> typeCol;
  @FXML private TableColumn<ProcessControlBlock, Integer> arrivalCol;
  @FXML private TableColumn<ProcessControlBlock, Integer> burstCol;
  @FXML private TableColumn<ProcessControlBlock, Integer> priorityCol;
  @FXML private TableColumn<ProcessControlBlock, String> actionsCol;

  // Role: Initialize TestCaseConfigController
  public TestCaseConfigController() {
    // Stage 1: Prepare state
    this(SimulationState.getInstance());
  }

  // Role: Initialize TestCaseConfigController
  public TestCaseConfigController(SimulationState state) {
    // Stage 1: Prepare state
    this.state = state;
  }

  // Role: Register the apply callback
  public void setOnApply(Runnable callback) {
    this.onApply = callback;
  }

  // Role: Wire controls, bind listeners, and apply initial state
  @FXML
  private void initialize() {
    // Stage 1: Wire controls and listeners
    state.addChangeListener(changeListener);
    configureTable();
    agingFormulaPreview.textProperty().bind(state.formulaTextProperty());

    // Stage 2: Apply initial model state
    ChangeListener<String> inputListener =
        (obs, oldValue, newValue) -> {
          if (!syncingInputs) {
            commitInputs();
          }
        };
    inputQuantum.textProperty().addListener(inputListener);
    inputContextSwitch.textProperty().addListener(inputListener);
    inputAging.textProperty().addListener(inputListener);

    // Stage 2: Apply initial model state
    state.presetProperty().addListener((obs, oldValue, newValue) -> syncPresetButtons());
    state
        .getProcesses()
        .addListener(
            (ListChangeListener<ProcessControlBlock>)
                change -> {
                  if (processTable != null) {
                    processTable.refresh();
                  }
                });

    syncInputsFromState();
    syncPresetButtons();
  }

  // Role: Refresh the view after a model change
  private void onSimulationChanged(SimulationChange change) {
    // Stage 1: Ignore unrelated changes
    if (processTable != null) {
      processTable.refresh();
    }
    syncPresetButtons();
  }

  // Role: Detach listeners and release view resources
  @Override
  public void dispose() {
    // Stage 1: Detach change listeners
    state.removeChangeListener(changeListener);
  }

  // Role: Configure the process table columns and editors
  private void configureTable() {
    // Stage 1: Create columns
    processTable.setEditable(true);
    processTable.setItems(state.getProcesses());

    // Stage 2: Attach cell factories
    pidCol.setCellValueFactory(new PropertyValueFactory<>("pid"));
    pidCol.setCellFactory(column ->
        new TableCell<ProcessControlBlock, String>() {
          @Override
          protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            setText(empty || item == null ? null : "● " + item);
            if (!empty && getTableRow() != null && getTableRow().getItem() != null) {
              String key = getTableRow().getItem().getColorKey();
              setStyle("-fx-text-fill: " + ThemeManager.getInstance().color(key) + ";");
            } else {
              setStyle("");
            }
          }
        });

    // Stage 2: Attach cell factories
    queueCol.setCellValueFactory(new PropertyValueFactory<>("tierLabel"));

    typeCol.setCellValueFactory(cell -> cell.getValue().typeProperty());
    typeCol.setCellFactory(ComboBoxTableCell.forTableColumn(ProcessType.types()));
    typeCol.setOnEditCommit(event -> {
      ProcessType type = event.getNewValue();
      if (type != null) {
        event.getRowValue().setType(type);
        state.markCustom();
        processTable.refresh();
      }
    });

    arrivalCol.setCellValueFactory(cell -> cell.getValue().arrivalProperty().asObject());
    arrivalCol.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
    arrivalCol.setOnEditCommit(
        commitInteger(value -> state.markCustom(), (process, value) -> process.setArrival(value)));

    burstCol.setCellValueFactory(cell -> cell.getValue().burstProperty().asObject());
    burstCol.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
    burstCol.setOnEditCommit(
        commitInteger(value -> state.markCustom(), (process, value) -> process.setBurst(value)));

    priorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty().asObject());
    priorityCol.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
    priorityCol.setOnEditCommit(
        commitInteger(value -> state.markCustom(), (process, value) -> process.setPriority(value)));

    actionsCol.setCellValueFactory(cell -> cell.getValue().pidProperty());
    actionsCol.setCellFactory(column ->
        new TableCell<ProcessControlBlock, String>() {
          private final Button delete = new Button("Delete");

          {
            delete.getStyleClass().add("table-action");
            delete.setOnAction(event -> {
              ProcessControlBlock process = getTableRow() == null ? null : getTableRow().getItem();
              if (process != null) {
                state.removeProcess(process);
              }
            });
          }

          @Override
          protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            setGraphic(empty ? null : delete);
          }
        });
  }

  // Role: Build an integer table-cell edit handler
  private javafx.event.EventHandler<TableColumn.CellEditEvent<ProcessControlBlock, Integer>>
      commitInteger(Consumer<Integer> afterChange, BiConsumer<ProcessControlBlock, Integer> edit) {
    // Stage 1: Prepare state
    return event -> {
      Integer value = event.getNewValue();
      if (value == null) {
        return;
      }
      edit.accept(event.getRowValue(), value);
      afterChange.accept(value);
      processTable.refresh();
    };
  }

  // Role: Select the baseline preset
  @FXML
  private void selectBaseline() {
    // Stage 1: Prepare state
    state.applyPreset(Preset.BASELINE);
    syncInputsFromState();
    syncPresetButtons();
  }

  // Role: Select the active-workload preset
  @FXML
  private void selectActive() {
    // Stage 1: Prepare state
    state.applyPreset(Preset.ACTIVE);
    syncInputsFromState();
    syncPresetButtons();
  }

  // Role: Select the custom preset
  @FXML
  private void selectCustom() {
    // Stage 1: Prepare state
    state.markCustom();
    syncPresetButtons();
  }

  // Role: Add a process row to the workload
  @FXML
  private void addProcess() {
    // Stage 1: Prepare state
    state.addProcess();
  }

  // Role: Replace the workload with a random one
  @FXML
  private void randomize() {
    // Stage 1: Prepare state
    state.randomizeWorkload();
    processTable.refresh();
  }

  // Role: Restore default parameters and processes
  @FXML
  private void resetDefaults() {
    // Stage 1: Prepare state
    state.resetDefaults();
    syncInputsFromState();
    syncPresetButtons();
    processTable.refresh();
  }

  // Role: Commit inputs and launch the simulation
  @FXML
  private void applyLaunch() {
    // Stage 1: Prepare state
    state.setRunning(false);
    onApply.run();
  }

  // Role: Write edited table cells into the process model
  private void commitInputs() {
    // Stage 1: Read edited cells
    int q = parse(inputQuantum.getText(), state.getQuantum());
    int cs = parse(inputContextSwitch.getText(), state.getContextSwitch());
    int aging = parse(inputAging.getText(), state.getAgingDivisor());
    state.setQuantum(q);
    state.setContextSwitch(cs);
    state.setAgingDivisor(aging);
    state.markCustom();
    syncPresetButtons();
  }

  // Role: Copy model processes into editable table rows
  private void syncInputsFromState() {
    // Stage 1: Read model processes
    syncingInputs = true;
    inputQuantum.setText(Integer.toString(state.getQuantum()));
    inputContextSwitch.setText(Integer.toString(state.getContextSwitch()));
    inputAging.setText(Integer.toString(state.getAgingDivisor()));
    syncingInputs = false;
  }

  // Role: Sync preset button styles
  private void syncPresetButtons() {
    // Stage 1: Prepare state
    Preset preset = state.getPreset();
    setPresetStyle(presetBaselineBtn, preset == Preset.BASELINE);
    setPresetStyle(presetActiveBtn, preset == Preset.ACTIVE);
    setPresetStyle(presetCustomBtn, preset == Preset.CUSTOM);
  }

  // Role: Apply selected styling to a preset card
  private void setPresetStyle(javafx.scene.Node node, boolean selected) {
    node.getStyleClass().removeAll("preset-selected", "preset-idle");
    node.getStyleClass().add(selected ? "preset-selected" : "preset-idle");
  }

  // Role: Parse text as an integer with a fallback
  private static int parse(String text, int fallback) {
    // Stage 1: Prepare state
    try {
      return Integer.parseInt(text.trim());
    } catch (Exception exception) {
      return fallback;
    }
  }
}
