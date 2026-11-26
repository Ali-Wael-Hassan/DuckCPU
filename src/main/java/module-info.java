module com.duckos {
  requires transitive javafx.controls;
  requires javafx.fxml;
  requires com.fasterxml.jackson.databind;

  opens com.duckos.controllers to
      javafx.fxml;
  opens com.duckos.controllers.cockpit to
      javafx.fxml;
  opens com.duckos.controllers.config to
      javafx.fxml;
  opens com.duckos.controllers.queues to
      javafx.fxml;

  exports com.duckos;
  exports com.duckos.data;
  exports com.duckos.enums;
  exports com.duckos.model.scheduler;
  exports com.duckos.model.state;
  exports com.duckos.theme;
  exports com.duckos.theme.palette;
}
