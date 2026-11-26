package com.duckos.enums;
// Role: Lists workload classes and their display metadata

/**
 * Workload class of a process. Type drives the semantic color used across
 * views
 */
public enum ProcessType {

  CPU_BOUND("CPU-Bound", "PRIMARY"),
  INTERACTIVE("Interactive", "TERTIARY"),
  BATCH("Batch", "SECONDARY");

  private static final ProcessType[] TYPES = values();

  private final String label;
  private final String colorKey;

  // Role: Initialize ProcessType
  ProcessType(String label, String colorKey) {
    // Stage 1: Prepare state
    this.label = label;
    this.colorKey = colorKey;
  }

  // Role: Return a safe copy of the process types
  public static ProcessType[] types() {
    // Stage 1: Prepare state.
    return TYPES.clone();
  }

  // Role: Map an index to a process type
  public static ProcessType fromIndex(int index) {
    // Stage 1: Prepare state
    return TYPES[Math.floorMod(index, TYPES.length)];
  }

  // Role: Return label
  public String getLabel() {
    // Stage 1: Read the stored value
    return label;
  }

  // Role: Return the semantic color key for this type
  public String colorKey() {
    // Stage 1: Prepare state.
    return colorKey;
  }

  // Role: Return the display label for this value
  @Override
  public String toString() {
    // Stage 1: Prepare state
    return label;
  }
}
