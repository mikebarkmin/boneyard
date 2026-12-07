package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.CellType;
import boneyard.core.model.Grid;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/**
 * The Mirror: a pattern that triggered in the previous play scores nothing, and every stone you
 * place walls off the mirrored cells on the other side of the grid; in the rage, the cells
 * mirrored top to bottom as well. It does not plan its moves: your play is its plan.
 */
public final class Mirror extends Boss {

  public Mirror() {
    super("mirror");
  }

  @Override
  protected int moveSize() {
    return 0;
  }

  /** Its move is the mirror walls: a broken seal makes it skip them too. */
  @Override
  public boolean moves() {
    return true;
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    for (Pattern p : ctx.table().lastTriggered()) {
      ctx.disable(p);
    }
  }

  @Override
  public void afterPlay(TableState table) {
    if (this.isStunned()) {
      return;
    }
    Grid grid = table.grid();
    for (PlacedStone s : table.lastPlay()) {
      for (Pos p : List.of(s.first(), s.second())) {
        List<Pos> mirrored = new java.util.ArrayList<>(List.of(new Pos(grid.width() - 1 - p.x(), p.y())));
        if (this.isEnraged()) {
          mirrored.add(new Pos(p.x(), grid.height() - 1 - p.y()));
        }
        for (Pos m : mirrored) {
          if (grid.isFree(m) && !this.seals().contains(m)) {
            grid.cell(m).setType(CellType.WALL);
          }
        }
      }
    }
  }
}
