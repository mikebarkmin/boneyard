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
 * place walls off the mirrored cells on the other side of the grid.
 */
public final class Mirror extends Boss {

  public Mirror() {
    super("mirror");
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    for (Pattern p : ctx.table().lastTriggered()) {
      ctx.disable(p);
    }
  }

  @Override
  public void afterPlay(TableState table) {
    Grid grid = table.grid();
    for (PlacedStone s : table.lastPlay()) {
      for (Pos p : List.of(s.first(), s.second())) {
        Pos mirrored = new Pos(grid.width() - 1 - p.x(), p.y());
        if (grid.isFree(mirrored)) {
          grid.cell(mirrored).setType(CellType.WALL);
        }
      }
    }
  }
}
