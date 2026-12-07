package boneyard.core.model;

import java.io.Serializable;

/** A stone half on the grid that new stones can attach to. */
public record OpenEnd(Pos pos, int value, PlacedStone owner) implements Serializable {

  /** The highest value this end may count before checking its cells' restrictions. */
  public int maxValue() {
    Placement placement = this.owner.placement();
    boolean first = this.pos.equals(placement.first());
    if (first && placement.end() != null) {
      // This half already has a joint. A double can accept another stone at the same value.
      return this.value;
    }
    Stone stone = this.owner.stone();
    return first == placement.firstIsTop() ? stone.top() + stone.ghostTop() : stone.bottom() + stone.ghostBottom();
  }

  public boolean fromDouble() {
    return this.owner.isDouble();
  }
}
