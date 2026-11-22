package com.duckos.controllers;

/** A page controller that can detach from shared simulation state when navigated away. */
public interface SimulationViewController {

  void dispose();
}
