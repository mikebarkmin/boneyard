package boneyard.core.model;

/**
 * A stone that lies on the grid.
 *
 * @param placement where and how it was placed
 * @param attachedTo the stone it was attached to, or null for the first stone
 * @param play the number of the play (1, 2, ...) in which it was placed
 */
public record PlacedStone(Placement placement, PlacedStone attachedTo, int play) {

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

  /** @return the number shown on the half that covers this cell */
  public int valueAt(Pos pos) {
    return this.first().equals(pos) ? this.placement.firstValue() : this.placement.secondValue();
  }

  public boolean isDouble() {
    return this.placement.firstValue() == this.placement.secondValue();
  }
}
