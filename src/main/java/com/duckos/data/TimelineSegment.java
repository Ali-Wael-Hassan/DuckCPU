package com.duckos.data;

// Role: One compressed Gantt block on the timeline

public class TimelineSegment {

  private final int start;
  private final int duration;
  private final String kind;
  private final String label;
  private final String detail;
  private final String colorKey;

  // Role: Initialize TimelineSegment
  public TimelineSegment(
      int start, int duration, String kind, String label, String detail, String colorKey) {
    // Stage 1: Prepare state
    this.start = start;
    this.duration = duration;
    this.kind = kind;
    this.label = label;
    this.detail = detail;
    this.colorKey = colorKey;
  }

  // Role: Return start
  public int getStart() {
    return start;
  }

  // Role: Return duration
  public int getDuration() {
    return duration;
  }

  // Role: Return end
  public int getEnd() {
    return start + duration;
  }

  // Role: Return kind
  public String getKind() {
    return kind;
  }

  // Role: Return label
  public String getLabel() {
    return label;
  }

  // Role: Return detail
  public String getDetail() {
    return detail;
  }

  // Role: Return color key
  public String getColorKey() {
    return colorKey;
  }
}
