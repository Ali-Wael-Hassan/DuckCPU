package com.duckos.controllers;
// Role: Defines cleanup behavior for simulation view controllers.

/** A page controller that can detach from shared simulation state when navigated away. */
public interface SimulationViewController {

  // Role: Detach listeners and release view resources.
  void dispose();
}
