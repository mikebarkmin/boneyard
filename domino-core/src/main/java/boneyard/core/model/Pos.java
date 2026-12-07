package boneyard.core.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** A cell position on the grid: column x, row y (row 0 is the top row). */
public record Pos(int x, int y) implements Serializable {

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
}
