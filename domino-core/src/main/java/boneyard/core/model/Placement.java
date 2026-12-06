package boneyard.core.model;

/**
 * A move: put a stone on two neighbouring cells.
 *
 * @param stone the stone from the hand
 * @param end the open end it attaches to, or null for the first stone of the table
 * @param first the cell of the half that touches the end
 * @param second the cell of the other half, which becomes a new open end
 * @param firstValue the number on the first half
 * @param secondValue the number on the second half
 * @param join how the joint matches
 */
public record Placement(Stone stone, OpenEnd end, Pos first, Pos second, int firstValue, int secondValue,
    JoinKind join) {

  /** @return whether the line turns at this stone (it does not continue straight) */
  public boolean isTurn() {
    if (this.end == null) {
      return false;
    }
    return this.end.pos().dirTo(this.first) != this.first.dirTo(this.second);
  }
}
