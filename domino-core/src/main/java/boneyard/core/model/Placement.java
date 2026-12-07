package boneyard.core.model;

import java.io.Serializable;

/**
 * A move: put a stone on two neighbouring cells.
 *
 * @param stone the stone from the hand
 * @param end the open end it attaches to, or null for the first stone of the table
 * @param first the cell of the half that touches the end
 * @param second the cell of the other half, which becomes a new open end
 * @param firstValue the number counted on the first half when placed
 * @param secondValue the number counted on the second half when placed
 * @param join how the joint matches
 * @param firstIsTop whether the stone's printed top half covers the first cell
 * @param endValue the number counted on the existing end at this joint, or 0 for the first stone
 */
public record Placement(Stone stone, OpenEnd end, Pos first, Pos second, int firstValue, int secondValue,
    JoinKind join, boolean firstIsTop, int endValue) implements Serializable {

  /** A placement with fixed pip values, such as a predefined board position. */
  public Placement(Stone stone, OpenEnd end, Pos first, Pos second, int firstValue, int secondValue, JoinKind join) {
    this(stone, end, first, second, firstValue, secondValue, join, firstValue == stone.top(),
        end == null ? 0 : end.value());
  }

  /** @return whether the line turns at this stone (it does not continue straight) */
  public boolean isTurn() {
    if (this.end == null) {
      return false;
    }
    return this.end.pos().dirTo(this.first) != this.first.dirTo(this.second);
  }
}
