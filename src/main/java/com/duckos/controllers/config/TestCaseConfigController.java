package com.duckos.controllers.config;

import com.duckos.controllers.SimulationViewController;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.duckos.model.Preset;
import com.duckos.model.ProcessControlBlock;
import com.duckos.model.ProcessType;
import com.duckos.model.SimulationChange;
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

  public TestCaseConfigController() {
    this(SimulationState.getInstance());
  }

  public TestCaseConfigController(SimulationState state) {
    this.state = state;
  }

  public void setOnApply(Runnable callback) {
    this.onApply = callback;
  }

  @FXML
  private void initialize() {
    state.addChangeListener(changeListener);
    configureTable();
    agingFormulaPreview.textProperty().bind(state.formulaTextProperty());

    ChangeListener<String> inputListener = (obs, oldValue, newValue) -> {
      if (!syncingInputs) {
        commitInputs();
      }
    };
    inputQuantum.textProperty().addListener(inputListener);
    inputContextSwitch.textProperty().addListener(inputListener);
    inputAging.textProperty().addListener(inputListener);

    state.presetProperty().addListener((obs, oldValue, newValue) -> syncPresetButtons());
    state.getProcesses().addListener((ListChangeListener<ProcessControlBlock>) change -> {
      if (processTable != null) {
        processTable.refresh();
      }
    });

    syncInputsFromState();
    syncPresetButtons();
  }

  private void onSimulationChanged(SimulationChange change) {
    if (processTable != null) {
      processTable.refresh();
    }
    syncPresetButtons();
  }

  @Override
  public void dispose() {
    state.removeChangeListener(changeListener);
  }

  private void configureTable() {
    processTable.setEditable(true);
    processTable.setItems(state.getProcesses());

    pidCol.setCellValueFactory(new PropertyValueFactory<>("pid"));
    pidCol.setCellFactory(column -> new TableCell<ProcessControlBlock, String>() {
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
    arrivalCol.setOnEditCommit(commitInteger(
        value -> state.markCustom(), (process, value) -> process.setArrival(value)));

    burstCol.setCellValueFactory(cell -> cell.getValue().burstProperty().asObject());
    burstCol.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
    burstCol.setOnEditCommit(commitInteger(
        value -> state.markCustom(), (process, value) -> process.setBurst(value)));

    priorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty().asObject());
    priorityCol.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
    priorityCol.setOnEditCommit(commitInteger(
        value -> state.markCustom(), (process, value) -> process.setPriority(value)));

    actionsCol.setCellValueFactory(cell -> cell.getValue().pidProperty());
    actionsCol.setCellFactory(column -> new TableCell<ProcessControlBlock, String>() {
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

  private javafx.event.EventHandler<TableColumn.CellEditEvent<ProcessControlBlock, Integer>> commitInteger(
      Consumer<Integer> afterChange, BiConsumer<ProcessControlBlock, Integer> edit) {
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

  @FXML
  private void selectBaseline() {
    state.applyPreset(Preset.BASELINE);
    syncInputsFromState();
    syncPresetButtons();
  }

  @FXML
  private void selectActive() {
    state.applyPreset(Preset.ACTIVE);
    syncInputsFromState();
    syncPresetButtons();
  }

  @FXML
  private void selectCustom() {
    state.markCustom();
    syncPresetButtons();
  }

  @FXML
  private void addProcess() {
    state.addProcess();
  }

  @FXML
  private void randomize() {
    state.randomizeWorkload();
    processTable.refresh();
  }

  @FXML
  private void resetDefaults() {
    state.resetDefaults();
    syncInputsFromState();
    syncPresetButtons();
    processTable.refresh();
  }

  @FXML
  private void applyLaunch() {
    state.setRunning(false);
    onApply.run();
  }

  private void commitInputs() {
    int q = parse(inputQuantum.getText(), state.getQuantum());
    int cs = parse(inputContextSwitch.getText(), state.getContextSwitch());
    int aging = parse(inputAging.getText(), state.getAgingDivisor());
    state.setQuantum(q);
    state.setContextSwitch(cs);
    state.setAgingDivisor(aging);
    state.markCustom();
    syncPresetButtons();
  }

  private void syncInputsFromState() {
    syncingInputs = true;
    inputQuantum.setText(Integer.toString(state.getQuantum()));
    inputContextSwitch.setText(Integer.toString(state.getContextSwitch()));
    inputAging.setText(Integer.toString(state.getAgingDivisor()));
    syncingInputs = false;
  }

  private void syncPresetButtons() {
    Preset preset = state.getPreset();
    setPresetStyle(presetBaselineBtn, preset == Preset.BASELINE);
    setPresetStyle(presetActiveBtn, preset == Preset.ACTIVE);
    setPresetStyle(presetCustomBtn, preset == Preset.CUSTOM);
  }

  private void setPresetStyle(javafx.scene.Node node, boolean selected) {
    node.getStyleClass().removeAll("preset-selected", "preset-idle");
    node.getStyleClass().add(selected ? "preset-selected" : "preset-idle");
  }

  private static int parse(String text, int fallback) {
    try {
      return Integer.parseInt(text.trim());
    } catch (Exception exception) {
      return fallback;
    }
  }
}
