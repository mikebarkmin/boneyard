package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.CellType;
import boneyard.core.model.Grid;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;
import java.util.ArrayList;
import java.util.List;

/** The Frost: three curse cells, and after every play the frost spreads to one more cell. */
public final class Frost extends Boss {

  public Frost() {
    super("frost");
  }

  @Override
  public void onTableStart(TableState table) {
    table.scatter(CellType.CURSE, 2);
  }

  @Override
  public void afterPlay(TableState table) {
    Grid grid = table.grid();
    List<Pos> candidates = new ArrayList<>();
    for (Pos p : grid.positions()) {
      if (grid.cell(p).type() == CellType.CURSE) {
        for (Pos n : p.neighbours()) {
          if (grid.isFree(n) && grid.cell(n).type() == CellType.NORMAL && !candidates.contains(n)) {
            candidates.add(n);
          }
        }
      }
    }
    if (!candidates.isEmpty()) {
      grid.cell(candidates.get(table.random().nextInt(candidates.size()))).setType(CellType.CURSE);
    }
  }
}
