package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.CellType;
import boneyard.core.model.Grid;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;

/** The Collapse: after every second play, the outermost ring of free cells turns into wall. */
public final class Collapse extends Boss {

  private int ring;
  private int plays;

  public Collapse() {
    super("collapse");
  }

  @Override
  public void onTableStart(TableState table) {
    this.ring = 0;
    this.plays = 0;
  }

  @Override
  public void afterPlay(TableState table) {
    // every second play: on the small board, a ring after every play would leave nothing by play 3
    if (++this.plays % 2 != 0) {
      return;
    }
    Grid grid = table.grid();
    for (Pos p : grid.positions()) {
      int depth = Math.min(Math.min(p.x(), p.y()), Math.min(grid.width() - 1 - p.x(), grid.height() - 1 - p.y()));
      if (depth == this.ring && grid.isFree(p)) {
        grid.cell(p).setType(CellType.WALL);
      }
    }
    this.ring++;
  }
}
