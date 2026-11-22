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

public class App extends Application {

  @Override
  public void start(Stage stage) throws IOException {
    SimulationState state = SimulationState.getInstance();
    FXMLLoader loader = MainController.createLoader("MainLayout.fxml", new MainController(state));
    Parent root = loader.load();
    Scene scene = new Scene(root, 1440, 900);
    ThemeManager.getInstance().attachScene(scene);

    stage.setTitle("DuckOS // Kernel Simulator");
    stage.setScene(scene);
    stage.show();
  }

  public static void main(String[] args) {
    launch(args);
  }
}
