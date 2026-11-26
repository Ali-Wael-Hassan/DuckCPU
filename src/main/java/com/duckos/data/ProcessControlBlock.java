package com.duckos.data;

import com.duckos.enums.ProcessState;
import com.duckos.enums.ProcessTier;
import com.duckos.enums.ProcessType;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

// Role: Holds static and runtime state for one simulated process.

/**
 * Process control block used as both config input and simulation runtime state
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

  private int agingTick;

  // Role: Initialize ProcessControlBlock
  public ProcessControlBlock() {
    // Stage 1: Prepare state
  }

  // Role: Initialize ProcessControlBlock
  public ProcessControlBlock(String pid, int arrival, int burst, int priority, ProcessType type) {
    // Stage 1: Prepare state
    this.pid.set(pid);
    this.arrival.set(arrival);
    this.burst.set(burst);
    this.priority.set(priority);
    setType(type);
    this.remaining.set(burst);
  }

  // Role: Create a detached copy of this process
  public ProcessControlBlock copy() {
    // Stage 1: Prepare state
    ProcessControlBlock copy = new ProcessControlBlock(getPid(), getArrival(), getBurst(),
        getPriority(), getType());
    copy.setTierLabel(getTierLabel());
    return copy;
  }

  // Role: Reset runtime-only fields before a new simulation
  public void resetRuntime() {
    // Stage 1: Prepare state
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

  // Role: Compute response time from lifecycle ticks
  public int responseTime() {
    // Stage 1: Prepare state
    return getFirstRunTick() < 0 ? -1 : Math.max(0, getFirstRunTick() - getArrival());
  }

  // Role: Compute turnaround time from lifecycle ticks
  public int turnaroundTime() {
    // Stage 1: Prepare state.
    return getFinishTick() < 0 ? -1 : Math.max(0, getFinishTick() - getArrival());
  }

  // Role: Compute waiting time from lifecycle ticks
  public int waitingTime() {
    // Stage 1: Prepare state
    return getFinishTick() < 0 ? -1
        : Math.max(0, getFinishTick() - getArrival() - getBurst());
  }

  // Role: Compute aged priority for this process
  public int effectivePriority(int agingDivisor) {
    // Stage 1: Prepare state
    int wait = getTier2EntryTick() < 0 ? 0 : Math.max(0, getTickForAging() - getTier2EntryTick());
    return getPriority() - wait / Math.max(1, agingDivisor);
  }

  // Role: Select the tick used for aging math
  private int getTickForAging() {
    // Stage 1: Read the stored value
    return agingTick;
  }

  // Role: Store the aging tick
  public void setAgingTick(int value) {
    // Stage 1: Store the supplied value
    agingTick = value;
  }

  // Role: Return pid
  public String getPid() {
    // Stage 1: Read the stored value
    return pid.get();
  }

  // Role: Store pid
  public void setPid(String value) {
    // Stage 1: Store the supplied value
    pid.set(value);
  }

  // Role: Expose pid as an observable property
  public StringProperty pidProperty() {
    // Stage 1: Expose the observable property
    return pid;
  }

  // Role: Return tier label
  public String getTierLabel() {
    // Stage 1: Read the stored value
    return tierLabel.get();
  }

  // Role: Store tier label
  public void setTierLabel(String value) {
    // Stage 1: Store the supplied value
    tierLabel.set(value);
  }

  // Role: Expose tier label as an observable property
  public StringProperty tierLabelProperty() {
    // Stage 1: Expose the observable property
    return tierLabel;
  }

  // Role: Return arrival
  public int getArrival() {
    // Stage 1: Read the stored value
    return arrival.get();
  }

  // Role: Store arrival
  public void setArrival(int value) {
    // Stage 1: Store the supplied value
    arrival.set(Math.max(0, value));
  }

  // Role: Expose arrival as an observable property
  public IntegerProperty arrivalProperty() {
    // Stage 1: Expose the observable property
    return arrival;
  }

  // Role: Return burst
  public int getBurst() {
    // Stage 1: Read the stored value
    return burst.get();
  }

  // Role: Store burst.
  public void setBurst(int value) {
    // Stage 1: Store the supplied value
    burst.set(Math.max(1, value));
  }

  // Role: Expose burst as an observable property
  public IntegerProperty burstProperty() {
    // Stage 1: Expose the observable property
    return burst;
  }

  // Role: Return priority
  public int getPriority() {
    // Stage 1: Read the stored value
    return priority.get();
  }

  // Role: Store priority
  public void setPriority(int value) {
    // Stage 1: Store the supplied value
    priority.set(Math.max(1, Math.min(10, value)));
  }

  // Role: Expose priority as an observable property
  public IntegerProperty priorityProperty() {
    // Stage 1: Expose the observable property
    return priority;
  }

  // Role: Return type
  public ProcessType getType() {
    // Stage 1: Read the stored value
    return type.get();
  }

  // Role: Store type.
  public void setType(ProcessType value) {
    // Stage 1: Store the supplied value
    ProcessType selected = value == null ? ProcessType.CPU_BOUND : value;
    type.set(selected);
    colorKey.set(selected.colorKey());
  }

  // Role: Expose type as an observable property
  public ObjectProperty<ProcessType> typeProperty() {
    // Stage 1: Expose the observable property
    return type;
  }

  // Role: Return color key
  public String getColorKey() {
    // Stage 1: Read the stored value
    return colorKey.get();
  }

  // Role: Return remaining
  public int getRemaining() {
    // Stage 1: Read the stored value
    return remaining.get();
  }

  // Role: Store remaining.
  public void setRemaining(int value) {
    // Stage 1: Store the supplied value
    remaining.set(Math.max(0, value));
  }

  // Role: Expose remaining as an observable property
  public IntegerProperty remainingProperty() {
    // Stage 1: Expose the observable property
    return remaining;
  }

  // Role: Return slice used
  public int getSliceUsed() {
    // Stage 1: Read the stored value
    return sliceUsed.get();
  }

  // Role: Store slice used
  public void setSliceUsed(int value) {
    // Stage 1: Store the supplied value
    sliceUsed.set(Math.max(0, value));
  }

  // Role: Expose slice used as an observable property
  public IntegerProperty sliceUsedProperty() {
    // Stage 1: Expose the observable property
    return sliceUsed;
  }

  // Role: Return first run tick
  public int getFirstRunTick() {
    // Stage 1: Read the stored value
    return firstRunTick.get();
  }

  // Role: Store first run tick
  public void setFirstRunTick(int value) {
    // Stage 1: Store the supplied value
    firstRunTick.set(value);
  }

  // Role: Expose first run tick as an observable property
  public IntegerProperty firstRunTickProperty() {
    // Stage 1: Expose the observable property
    return firstRunTick;
  }

  // Role: Return finish tick
  public int getFinishTick() {
    // Stage 1: Read the stored value
    return finishTick.get();
  }

  // Role: Store finish tick
  public void setFinishTick(int value) {
    // Stage 1: Store the supplied value
    finishTick.set(value);
  }

  // Role: Expose finish tick as an observable property
  public IntegerProperty finishTickProperty() {
    // Stage 1: Expose the observable property
    return finishTick;
  }

  // Role: Return tier2 entry tick
  public int getTier2EntryTick() {
    // Stage 1: Read the stored value
    return tier2EntryTick.get();
  }

  // Role: Store tier2 entry tick
  public void setTier2EntryTick(int value) {
    // Stage 1: Store the supplied value
    tier2EntryTick.set(value);
  }

  // Role: Expose tier2 entry tick as an observable property
  public IntegerProperty tier2EntryTickProperty() {
    // Stage 1: Expose the observable property
    return tier2EntryTick;
  }

  // Role: Return demotion tick
  public int getDemotionTick() {
    // Stage 1: Read the stored value
    return demotionTick.get();
  }

  // Role: Store demotion tick
  public void setDemotionTick(int value) {
    // Stage 1: Store the supplied value
    demotionTick.set(value);
  }

  // Role: Expose demotion tick as an observable property
  public IntegerProperty demotionTickProperty() {
    // Stage 1: Expose the observable property
    return demotionTick;
  }

  // Role: Return wait ticks.
  public int getWaitTicks() {
    // Stage 1: Read the stored value
    return waitTicks.get();
  }

  // Role: Store wait ticks
  public void setWaitTicks(int value) {
    // Stage 1: Store the supplied value
    waitTicks.set(Math.max(0, value));
  }

  // Role: Expose wait ticks as an observable property
  public IntegerProperty waitTicksProperty() {
    // Stage 1: Expose the observable property
    return waitTicks;
  }

  // Role: Return state.
  public ProcessState getState() {
    // Stage 1: Read the stored value
    return state.get();
  }

  // Role: Store state.
  public void setState(ProcessState value) {
    // Stage 1: Store the supplied value
    state.set(value);
  }

  // Role: Expose state as an observable property
  public ObjectProperty<ProcessState> stateProperty() {
    // Stage 1: Expose the observable property
    return state;
  }

  // Role: Return tier
  public ProcessTier getTier() {
    // Stage 1: Read the stored value
    return tier.get();
  }

  // Role: Store tier
  public void setTier(ProcessTier value) {
    // Stage 1: Store the supplied value
    tier.set(value);
  }

  // Role: Expose tier as an observable property
  public ObjectProperty<ProcessTier> tierProperty() {
    // Stage 1: Expose the observable property
    return tier;
  }

  // Role: Return demotion reason
  public String getDemotionReason() {
    // Stage 1: Read the stored value
    return demotionReason.get();
  }

  // Role: Store demotion reason.
  public void setDemotionReason(String value) {
    // Stage 1: Store the supplied value
    demotionReason.set(value);
  }

  // Role: Expose demotion reason as an observable property
  public StringProperty demotionReasonProperty() {
    // Stage 1: Expose the observable property
    return demotionReason;
  }
}
