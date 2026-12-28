package boneyard.core.model;

import java.util.List;

/** A stone on the grid, with its placement and the pip values currently counted on each half. */
public final class PlacedStone {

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

  /** The placed stone in a save file: references are indices into the grid's placed list. */
  public static final class Saved {
    public Placement.Saved placement;
    /** The index of the stone this one hangs on in the grid's placed list, or -1. */
    public int attachedTo = -1;
    public int play;
    public int firstValue;
    public int secondValue;
  }

  /** @return this stone as save data; {@code placed} are the grid's placed stones, for the indices */
  public Saved save(List<PlacedStone> placed) {
    Saved saved = new Saved();
    saved.placement = this.placement.save(placed);
    saved.attachedTo = this.attachedTo == null ? -1 : placed.indexOf(this.attachedTo);
    saved.play = this.play;
    saved.firstValue = this.firstValue;
    saved.secondValue = this.secondValue;
    return saved;
  }

  /**
   * Rebuilds a placed stone from its save data. {@code placed} are the stones restored so far: the
   * stone this one hangs on and the owner of its joint are always earlier ones.
   */
  public static PlacedStone restore(Saved saved, StoneCache stones, List<PlacedStone> placed) {
    Placement placement = Placement.restore(saved.placement, stones, placed);
    PlacedStone attached = saved.attachedTo < 0 ? null : placed.get(saved.attachedTo);
    PlacedStone stone = new PlacedStone(placement, attached, saved.play);
    stone.firstValue = saved.firstValue;
    stone.secondValue = saved.secondValue;
    return stone;
  }
}
