package com.duckos.model;

public class TimelineSegment {

  private final int start;
  private final int duration;
  private final String kind;
  private final String label;
  private final String detail;
  private final String colorKey;

  public TimelineSegment(int start, int duration, String kind, String label, String detail,
      String colorKey) {
    this.start = start;
    this.duration = duration;
    this.kind = kind;
    this.label = label;
    this.detail = detail;
    this.colorKey = colorKey;
  }

  public int getStart() {
    return start;
  }

  public int getDuration() {
    return duration;
  }

  public int getEnd() {
    return start + duration;
  }

  public String getKind() {
    return kind;
  }

  public String getLabel() {
    return label;
  }

  public String getDetail() {
    return detail;
  }

  public String getColorKey() {
    return colorKey;
  }
}
