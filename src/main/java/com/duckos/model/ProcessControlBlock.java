package com.duckos.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Process control block used as both config input and simulation runtime state.
 */
public class ProcessControlBlock {

  private final StringProperty pid = new SimpleStringProperty(this, "pid", "P1");
  private final StringProperty tierLabel = new SimpleStringProperty(this, "tierLabel", "TIER 1 (Q0)");
  private final IntegerProperty arrival = new SimpleIntegerProperty(this, "arrival", 0);
  private final IntegerProperty burst = new SimpleIntegerProperty(this, "burst", 1);
  private final IntegerProperty priority = new SimpleIntegerProperty(this, "priority", 1);
  private final ObjectProperty<ProcessType> type = new SimpleObjectProperty<>(this, "type", ProcessType.CPU_BOUND);
  private final StringProperty colorKey = new SimpleStringProperty(this, "colorKey", "PRIMARY");

  private final IntegerProperty remaining = new SimpleIntegerProperty(this, "remaining", 1);
  private final IntegerProperty sliceUsed = new SimpleIntegerProperty(this, "sliceUsed", 0);
  private final IntegerProperty firstRunTick = new SimpleIntegerProperty(this, "firstRunTick", -1);
  private final IntegerProperty finishTick = new SimpleIntegerProperty(this, "finishTick", -1);
  private final IntegerProperty tier2EntryTick = new SimpleIntegerProperty(this, "tier2EntryTick", -1);
  private final IntegerProperty demotionTick = new SimpleIntegerProperty(this, "demotionTick", -1);
  private final IntegerProperty waitTicks = new SimpleIntegerProperty(this, "waitTicks", 0);
  private final ObjectProperty<ProcessState> state = new SimpleObjectProperty<>(this, "state", ProcessState.NEW);
  private final ObjectProperty<ProcessTier> tier = new SimpleObjectProperty<>(this, "tier", ProcessTier.T1);
  private final StringProperty demotionReason = new SimpleStringProperty(this, "demotionReason", "");

  public ProcessControlBlock() {
  }

  public ProcessControlBlock(String pid, int arrival, int burst, int priority, ProcessType type) {
    this.pid.set(pid);
    this.arrival.set(arrival);
    this.burst.set(burst);
    this.priority.set(priority);
    setType(type);
    this.remaining.set(burst);
  }

  public ProcessControlBlock copy() {
    ProcessControlBlock copy = new ProcessControlBlock(getPid(), getArrival(), getBurst(),
        getPriority(), getType());
    copy.setTierLabel(getTierLabel());
    return copy;
  }

  public void resetRuntime() {
    remaining.set(Math.max(1, getBurst()));
    sliceUsed.set(0);
    firstRunTick.set(-1);
    finishTick.set(-1);
    tier2EntryTick.set(-1);
    demotionTick.set(-1);
    waitTicks.set(0);
    state.set(ProcessState.NEW);
    tier.set(ProcessTier.T1);
    demotionReason.set("");
  }

  public int responseTime() {
    return getFirstRunTick() < 0 ? -1 : Math.max(0, getFirstRunTick() - getArrival());
  }

  public int turnaroundTime() {
    return getFinishTick() < 0 ? -1 : Math.max(0, getFinishTick() - getArrival());
  }

  public int waitingTime() {
    return getFinishTick() < 0 ? -1
        : Math.max(0, getFinishTick() - getArrival() - getBurst());
  }

  public int effectivePriority(int agingDivisor) {
    int wait = getTier2EntryTick() < 0 ? 0 : Math.max(0, getTickForAging() - getTier2EntryTick());
    return getPriority() - wait / Math.max(1, agingDivisor);
  }

  private int getTickForAging() {
    return agingTick;
  }

  private int agingTick;

  public void setAgingTick(int value) {
    agingTick = value;
  }

  public String getPid() {
    return pid.get();
  }

  public void setPid(String value) {
    pid.set(value);
  }

  public StringProperty pidProperty() {
    return pid;
  }

  public String getTierLabel() {
    return tierLabel.get();
  }

  public void setTierLabel(String value) {
    tierLabel.set(value);
  }

  public StringProperty tierLabelProperty() {
    return tierLabel;
  }

  public int getArrival() {
    return arrival.get();
  }

  public void setArrival(int value) {
    arrival.set(Math.max(0, value));
  }

  public IntegerProperty arrivalProperty() {
    return arrival;
  }

  public int getBurst() {
    return burst.get();
  }

  public void setBurst(int value) {
    burst.set(Math.max(1, value));
  }

  public IntegerProperty burstProperty() {
    return burst;
  }

  public int getPriority() {
    return priority.get();
  }

  public void setPriority(int value) {
    priority.set(Math.max(1, Math.min(10, value)));
  }

  public IntegerProperty priorityProperty() {
    return priority;
  }

  public ProcessType getType() {
    return type.get();
  }

  public void setType(ProcessType value) {
    ProcessType selected = value == null ? ProcessType.CPU_BOUND : value;
    type.set(selected);
    colorKey.set(selected.colorKey());
  }

  public ObjectProperty<ProcessType> typeProperty() {
    return type;
  }

  public String getColorKey() {
    return colorKey.get();
  }

  public int getRemaining() {
    return remaining.get();
  }

  public void setRemaining(int value) {
    remaining.set(Math.max(0, value));
  }

  public IntegerProperty remainingProperty() {
    return remaining;
  }

  public int getSliceUsed() {
    return sliceUsed.get();
  }

  public void setSliceUsed(int value) {
    sliceUsed.set(Math.max(0, value));
  }

  public IntegerProperty sliceUsedProperty() {
    return sliceUsed;
  }

  public int getFirstRunTick() {
    return firstRunTick.get();
  }

  public void setFirstRunTick(int value) {
    firstRunTick.set(value);
  }

  public IntegerProperty firstRunTickProperty() {
    return firstRunTick;
  }

  public int getFinishTick() {
    return finishTick.get();
  }

  public void setFinishTick(int value) {
    finishTick.set(value);
  }

  public IntegerProperty finishTickProperty() {
    return finishTick;
  }

  public int getTier2EntryTick() {
    return tier2EntryTick.get();
  }

  public void setTier2EntryTick(int value) {
    tier2EntryTick.set(value);
  }

  public IntegerProperty tier2EntryTickProperty() {
    return tier2EntryTick;
  }

  public int getDemotionTick() {
    return demotionTick.get();
  }

  public void setDemotionTick(int value) {
    demotionTick.set(value);
  }

  public IntegerProperty demotionTickProperty() {
    return demotionTick;
  }

  public int getWaitTicks() {
    return waitTicks.get();
  }

  public void setWaitTicks(int value) {
    waitTicks.set(Math.max(0, value));
  }

  public IntegerProperty waitTicksProperty() {
    return waitTicks;
  }

  public ProcessState getState() {
    return state.get();
  }

  public void setState(ProcessState value) {
    state.set(value);
  }

  public ObjectProperty<ProcessState> stateProperty() {
    return state;
  }

  public ProcessTier getTier() {
    return tier.get();
  }

  public void setTier(ProcessTier value) {
    tier.set(value);
  }

  public ObjectProperty<ProcessTier> tierProperty() {
    return tier;
  }

  public String getDemotionReason() {
    return demotionReason.get();
  }

  public void setDemotionReason(String value) {
    demotionReason.set(value);
  }

  public StringProperty demotionReasonProperty() {
    return demotionReason;
  }
}
