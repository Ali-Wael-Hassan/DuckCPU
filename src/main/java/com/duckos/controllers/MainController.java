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

// Role: Coordinates navigation between cockpit, test-case, and queue screens.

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

  // Role: Initialize MainController.
  public MainController() {
    // Stage 1: Prepare state.
    this(SimulationState.getInstance());
  }

  // Role: Initialize MainController.
  public MainController(final SimulationState state) {
    // Stage 1: Prepare state.
    this.state = state;
  }

  // Role: Build an FXML loader bound to a controller.
  public static FXMLLoader createLoader(final String page, final Object controller) {
    // Stage 1: Prepare state.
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
  // Role: Wire controls, bind listeners, and apply initial state.
  @FXML
  private void initialize() {
    // Stage 1: Wire controls and listeners.
    shellClock.textProperty().bind(state.shellClockTextProperty());
    shellAlgo.textProperty().bind(state.algorithmTextProperty());
    themeBtn.textProperty().bind(ThemeManager.getInstance().labelProperty());
    showSimulationPage();
  }

  // Role: Load a page into the content area.
  private void loadPage(final String page, final Object controller, final Button... activeButtons) {
    // Stage 1: Prepare state.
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

  // Role: Highlight the active navigation buttons.
  private void markActive(final Button... activeButtons) {
    // Stage 1: Prepare state.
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

  // Role: Open the test-case configuration page.
  private void openTestCases() {
    // Stage 1: Prepare state.
    // Loads the config page
    TestCaseConfigController controller = new TestCaseConfigController(state);
    loadPage("config/TestCaseConfig.fxml", controller, navTests, sideProfiles);
    controller.setOnApply(this::showSimulationPage);
  }

  // Role: Open the queue-architecture page.
  private void openQueues() {
    // Stage 1: Prepare state.
    // Initialize and loads the queues page
    QueueArchitectureController controller = new QueueArchitectureController(state);
    loadPage("queues/QueueArchitecture.fxml", controller, navQueues, sideQueues);
    controller.setOnBack(this::showSimulationPage);
  }

  // Role: Show the simulation cockpit page.
  private void showSimulationPage() {
    // Stage 1: Prepare state.
    // Initialize and loads the main page
    SimulationCockpitController controller = new SimulationCockpitController(state);
    loadPage("cockpit/SimulationCockpit.fxml", controller, navSimulation, sideCore);
    controller.setOnShowConfig(this::openTestCases);
    controller.setOnShowQueues(this::openQueues);
  }

  // Role: Show the queue-architecture page.
  @FXML
  private void showQueues() {
    // Stage 1: Prepare state.
    openQueues();
  }

  // Role: Show the simulation page.
  @FXML
  private void showSimulation() {
    // Stage 1: Prepare state.
    showSimulationPage();
  }

  // Role: Show the test-case page.
  @FXML
  private void showTestCases() {
    // Stage 1: Prepare state.
    openTestCases();
  }

  // Role: Cycle to the next theme mode.
  @FXML
  private void toggleTheme() {
    // Stage 1: Prepare state.
    // Cycles between light, dark, noctalia/Xsouce themes. Sad windows users :>
    ThemeManager.getInstance().cycle();
  }
}
