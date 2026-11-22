package com.duckos.model;

public record SimulationConfig(Algorithm algorithm, int quantum, int contextSwitch,
    int agingDivisor) {

  public SimulationConfig {
    if (quantum < 1) {
      quantum = 1;
    }
    if (contextSwitch < 0) {
      contextSwitch = 0;
    }
    if (agingDivisor < 1) {
      agingDivisor = 1;
    }
  }
}
