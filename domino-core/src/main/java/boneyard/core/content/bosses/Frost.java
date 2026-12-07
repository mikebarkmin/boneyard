package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.CellType;
import boneyard.core.model.Grid;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;
import java.util.List;

/**
 * The Frost: two curse cells, and after every play the frost creeps one cell on, toward the play:
 * a free cell next to a curse cell, the one closest to an open end.
 */
public final class Frost extends Boss {

  public Frost() {
    super("frost");
  }

  @Override
  public void onTableStart(TableState table) {
    table.scatter(CellType.CURSE, 2);
  }

  @Override
  protected int moveSize() {
    return 1;
  }

  @Override
  protected List<Pos> plan(TableState table, int count) {
    Grid grid = table.grid();
    return this.nearPlay(table, p -> this.canTarget(table, p)
        && p.neighbours().stream().anyMatch(n -> grid.inBounds(n) && grid.cell(n).type() == CellType.CURSE), count);
  }

  @Override
  protected void change(TableState table, Pos p) {
    table.grid().cell(p).setType(CellType.CURSE);
  }
}
