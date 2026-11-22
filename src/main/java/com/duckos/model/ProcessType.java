package com.duckos.model;

/**
 * Workload class of a process. Type drives the semantic color used across
 * views.
 */
public enum ProcessType {

  CPU_BOUND("CPU-Bound", "PRIMARY"),
  INTERACTIVE("Interactive", "TERTIARY"),
  BATCH("Batch", "SECONDARY");

  private static final ProcessType[] TYPES = values();

  private final String label;
  private final String colorKey;

  ProcessType(String label, String colorKey) {
    this.label = label;
    this.colorKey = colorKey;
  }

  public static ProcessType[] types() {
    return TYPES.clone();
  }

  public static ProcessType fromIndex(int index) {
    return TYPES[Math.floorMod(index, TYPES.length)];
  }

  public String getLabel() {
    return label;
  }

  public String colorKey() {
    return colorKey;
  }

  @Override
  public String toString() {
    return label;
  }
}
