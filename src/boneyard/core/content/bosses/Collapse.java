package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.CellType;
import boneyard.core.model.Grid;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;
import java.util.ArrayList;
import java.util.List;

/**
 * The Collapse: after every play the outermost row or column that still has free cells falls in,
 * the one farthest from your stones: the grid shrinks behind you and pushes you into a corner.
 */
public final class Collapse extends Boss {

  public Collapse() {
    super("collapse");
  }

  /** One edge line per move, two in the rage. */
  @Override
  protected int moveSize() {
    return 1;
  }

  /** Any free cell falls in, whatever lies on it. */
  @Override
  protected boolean canTarget(TableState table, Pos p) {
    return table.grid().isFree(p) && !this.seals().contains(p);
  }

  @Override
  protected List<Pos> plan(TableState table, int lines) {
    Grid grid = table.grid();
    // where the stones lie: their centre, or the middle of an empty grid
    double cx = (grid.width() - 1) / 2.0;
    double cy = (grid.height() - 1) / 2.0;
    if (!grid.isEmpty()) {
      double sx = 0;
      double sy = 0;
      for (PlacedStone s : grid.placed()) {
        sx += s.first().x() + s.second().x();
        sy += s.first().y() + s.second().y();
      }
      cx = sx / (2.0 * grid.placed().size());
      cy = sy / (2.0 * grid.placed().size());
    }
    List<Pos> result = new ArrayList<>();
    int left = 0;
    int right = grid.width() - 1;
    int top = 0;
    int bottom = grid.height() - 1;
    for (int n = 0; n < lines; n++) {
      // the outermost lines that still hold a free cell
      while (left <= right && this.line(table, left, true).isEmpty()) {
        left++;
      }
      while (right >= left && this.line(table, right, true).isEmpty()) {
        right--;
      }
      while (top <= bottom && this.line(table, top, false).isEmpty()) {
        top++;
      }
      while (bottom >= top && this.line(table, bottom, false).isEmpty()) {
        bottom--;
      }
      if (left > right || top > bottom) {
        break;
      }
      double[] far = {cx - left, right - cx, cy - top, bottom - cy};
      int side = 0;
      for (int i = 1; i < 4; i++) {
        if (far[i] > far[side]) {
          side = i;
        }
      }
      List<Pos> line = switch (side) {
        case 0 -> this.line(table, left++, true);
        case 1 -> this.line(table, right--, true);
        case 2 -> this.line(table, top++, false);
        default -> this.line(table, bottom--, false);
      };
      result.addAll(line);
    }
    return result;
  }

  /** @return the cells of a column ({@code column}) or row that can fall in */
  private List<Pos> line(TableState table, int index, boolean column) {
    Grid grid = table.grid();
    List<Pos> cells = new ArrayList<>();
    int length = column ? grid.height() : grid.width();
    for (int i = 0; i < length; i++) {
      Pos p = column ? new Pos(index, i) : new Pos(i, index);
      if (this.canTarget(table, p)) {
        cells.add(p);
      }
    }
    return cells;
  }

  @Override
  protected void change(TableState table, Pos p) {
    table.grid().cell(p).setType(CellType.WALL);
  }
}
