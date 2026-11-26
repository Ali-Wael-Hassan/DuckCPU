package com.duckos;

import java.io.IOException;

import com.duckos.controllers.MainController;
import com.duckos.model.state.SimulationState;
import com.duckos.theme.ThemeManager;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

// Role: Launches the JavaFX application.

public class App extends Application {

  // Role: Build and show the main scene.
  @Override
  public void start(Stage stage) throws IOException {
    // Stage 1: Prepare state.
    SimulationState state = SimulationState.getInstance();
    FXMLLoader loader = MainController.createLoader("MainLayout.fxml", new MainController(state));
    Parent root = loader.load();
    Scene scene = new Scene(root, 1440, 900);
    ThemeManager.getInstance().attachScene(scene);

    stage.setTitle("DuckOS // Kernel Simulator");
    stage.setScene(scene);
    stage.show();
  }

  // Role: Launch the JavaFX application.
  public static void main(String[] args) {
    // Stage 1: Prepare state.
    launch(args);
  }
}
