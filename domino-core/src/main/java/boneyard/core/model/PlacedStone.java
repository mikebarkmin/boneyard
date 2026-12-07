package boneyard.core.model;

import java.io.Serializable;

/** A stone on the grid, with its placement and the pip values currently counted on each half. */
public final class PlacedStone implements Serializable {

  private static final long serialVersionUID = 1L;

  private final Placement placement;
  private final PlacedStone attachedTo;
  private final int play;
  private int firstValue;
  private int secondValue;

  public PlacedStone(Placement placement, PlacedStone attachedTo, int play) {
    this.placement = placement;
    this.attachedTo = attachedTo;
    this.play = play;
    this.firstValue = placement.firstValue();
    this.secondValue = placement.secondValue();
  }

  public Placement placement() {
    return this.placement;
  }

  public PlacedStone attachedTo() {
    return this.attachedTo;
  }

  public int play() {
    return this.play;
  }

  public Stone stone() {
    return this.placement.stone();
  }

  public Pos first() {
    return this.placement.first();
  }

  public Pos second() {
    return this.placement.second();
  }

  public boolean covers(Pos pos) {
    return this.first().equals(pos) || this.second().equals(pos);
  }

  /** The number this half currently counts. */
  public int valueAt(Pos pos) {
    return this.first().equals(pos) ? this.firstValue : this.secondValue;
  }

  void setValueAt(Pos pos, int value) {
    if (this.first().equals(pos)) {
      this.firstValue = value;
    } else {
      this.secondValue = value;
    }
  }

  public boolean isDouble() {
    return this.firstValue == this.secondValue;
  }
}
