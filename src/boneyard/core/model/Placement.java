package boneyard.core.model;

import java.util.List;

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
    JoinKind join, boolean firstIsTop, int endValue) {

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

  /** The placement in a save file. Public fields: the save format writes them as JSON. */
  public static final class Saved {
    public Stone.Saved stone;
    public OpenEnd.Saved end;
    public Pos.Saved first;
    public Pos.Saved second;
    public int firstValue;
    public int secondValue;
    public JoinKind join;
    public boolean firstIsTop;
    public int endValue;
  }

  /** @return this placement as save data; {@code placed} are the grid's placed stones, for indices */
  public Saved save(List<PlacedStone> placed) {
    Saved saved = new Saved();
    saved.stone = this.stone.save();
    saved.end = this.end == null ? null : this.end.save(placed);
    saved.first = this.first.save();
    saved.second = this.second.save();
    saved.firstValue = this.firstValue;
    saved.secondValue = this.secondValue;
    saved.join = this.join;
    saved.firstIsTop = this.firstIsTop;
    saved.endValue = this.endValue;
    return saved;
  }

  /** Rebuilds a placement from its save data; the stone comes from the cache, so it stays shared. */
  public static Placement restore(Saved saved, StoneCache stones, List<PlacedStone> placed) {
    return new Placement(stones.get(saved.stone), saved.end == null ? null : OpenEnd.restore(saved.end, placed),
        Pos.restore(saved.first), Pos.restore(saved.second), saved.firstValue, saved.secondValue, saved.join,
        saved.firstIsTop, saved.endValue);
  }
}
