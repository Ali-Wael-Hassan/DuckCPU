package com.duckos.controllers;

import java.io.IOException;

import com.duckos.controllers.cockpit.SimulationCockpitController;
import com.duckos.controllers.config.TestCaseConfigController;
import com.duckos.controllers.queues.QueueArchitectureController;
import com.duckos.model.state.SimulationState;
import com.duckos.theme.ThemeManager;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

public class MainController {

  // State of the current simulation using state + singleton patterns
  private final SimulationState state;

  // What content currently begin shown so it highlight the correct page
  private SimulationViewController currentPage;

  // Layout fxml contents
  @FXML
  private StackPane contentArea;
  @FXML
  private Button navSimulation;
  @FXML
  private Button navQueues;
  @FXML
  private Button navTests;
  @FXML
  private Button sideCore;
  @FXML
  private Button sideQueues;
  @FXML
  private Button sideProfiles;
  @FXML
  private Button themeBtn;
  @FXML
  private Label shellClock;
  @FXML
  private Label shellAlgo;

  public MainController() {
    this(SimulationState.getInstance());
  }

  public MainController(final SimulationState state) {
    this.state = state;
  }

  public static FXMLLoader createLoader(final String page, final Object controller) {
    FXMLLoader loader = new FXMLLoader(
        MainController.class.getResource("/com/duckos/views/" + page));
    loader.setControllerFactory(type -> {
      if (type.isInstance(controller)) {
        return controller;
      }
      try {
        return type.getDeclaredConstructor().newInstance();
      } catch (ReflectiveOperationException exception) {
        throw new IllegalStateException("Cannot create controller: " + type.getName(), exception);
      }
    });
    return loader;
  }

  // Initialize the page
  @FXML
  private void initialize() {
    shellClock.textProperty().bind(state.shellClockTextProperty());
    shellAlgo.textProperty().bind(state.algorithmTextProperty());
    themeBtn.textProperty().bind(ThemeManager.getInstance().labelProperty());
    showSimulationPage();
  }

  private void loadPage(final String page, final Object controller, final Button... activeButtons) {
    if (currentPage != null) {
      currentPage.dispose();
      currentPage = null;
    }
    try {
      Parent root = createLoader(page, controller).load();
      if (controller instanceof SimulationViewController viewController) {
        currentPage = viewController;
      }
      contentArea.getChildren().setAll(root);
      markActive(activeButtons);
    } catch (IOException exception) {
      throw new IllegalStateException("Cannot load page: " + page, exception);
    }
  }

  private void markActive(final Button... activeButtons) {
    for (Button button : new Button[] {navSimulation, navQueues, navTests, sideCore, sideQueues,
        sideProfiles}) {
      button.getStyleClass().remove("active-nav");
    }
    for (Button button : activeButtons) {
      if (button != null && !button.getStyleClass().contains("active-nav")) {
        button.getStyleClass().add("active-nav");
      }
    }
  }

  private void openTestCases() {
    // Loads the config page
    TestCaseConfigController controller = new TestCaseConfigController(state);
    loadPage("config/TestCaseConfig.fxml", controller, navTests, sideProfiles);
    controller.setOnApply(this::showSimulationPage);
  }

  private void openQueues() {
    // Initialize and loads the queues page
    QueueArchitectureController controller = new QueueArchitectureController(state);
    loadPage("queues/QueueArchitecture.fxml", controller, navQueues, sideQueues);
    controller.setOnBack(this::showSimulationPage);
  }

  private void showSimulationPage() {
    // Initialize and loads the main page
    SimulationCockpitController controller = new SimulationCockpitController(state);
    loadPage("cockpit/SimulationCockpit.fxml", controller, navSimulation, sideCore);
    controller.setOnShowConfig(this::openTestCases);
    controller.setOnShowQueues(this::openQueues);
  }

  @FXML
  private void showQueues() {
    openQueues();
  }

  @FXML
  private void showSimulation() {
    showSimulationPage();
  }

  @FXML
  private void showTestCases() {
    openTestCases();
  }

  @FXML
  private void toggleTheme() {
    // Cycles between light, dark, noctalia/Xsouce themes. Sad windows users :>
    ThemeManager.getInstance().cycle();
  }
}
