package boneyard.core.model;

import java.util.ArrayList;
import java.util.List;

/** A cell position on the grid: column x, row y (row 0 is the top row). */
public record Pos(int x, int y) {

  public Pos step(Dir dir) {
    return new Pos(this.x + dir.dx, this.y + dir.dy);
  }

  public List<Pos> neighbours() {
    List<Pos> result = new ArrayList<>(4);
    for (Dir d : Dir.values()) {
      result.add(this.step(d));
    }
    return result;
  }

  public boolean isNeighbour(Pos other) {
    return Math.abs(this.x - other.x) + Math.abs(this.y - other.y) == 1;
  }

  /** @return the direction from this cell to a neighbouring cell */
  public Dir dirTo(Pos other) {
    for (Dir d : Dir.values()) {
      if (this.step(d).equals(other)) {
        return d;
      }
    }
    throw new IllegalArgumentException(other + " is not next to " + this);
  }

  /** The position in a save file. Public fields: the save format writes them as JSON. */
  public static final class Saved {
    public int x;
    public int y;
  }

  /** @return this position as save data */
  public Saved save() {
    Saved saved = new Saved();
    saved.x = this.x;
    saved.y = this.y;
    return saved;
  }

  /** Rebuilds a position from its save data. */
  public static Pos restore(Saved saved) {
    return new Pos(saved.x, saved.y);
  }
}
