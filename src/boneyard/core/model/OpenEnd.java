package boneyard.core.model;

import java.util.List;

/** A stone half on the grid that new stones can attach to. */
public record OpenEnd(Pos pos, int value, PlacedStone owner) {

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

  /** The open end in a save file: the owner as the index of its stone in the grid's placed list. */
  public static final class Saved {
    public Pos.Saved pos;
    public int value;
    /** The index of the owner in the grid's placed stones. */
    public int owner;
  }

  /** @return this end as save data; {@code placed} are the grid's placed stones, for the owner index */
  public Saved save(List<PlacedStone> placed) {
    Saved saved = new Saved();
    saved.pos = this.pos.save();
    saved.value = this.value;
    saved.owner = placed.indexOf(this.owner);
    return saved;
  }

  /** Rebuilds an end from its save data. */
  public static OpenEnd restore(Saved saved, List<PlacedStone> placed) {
    return new OpenEnd(Pos.restore(saved.pos), saved.value, placed.get(saved.owner));
  }
}
