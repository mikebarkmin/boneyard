package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.Cell;
import boneyard.core.model.CellType;
import boneyard.core.model.Restriction;
import boneyard.core.run.TableState;
import boneyard.core.scoring.ScoreContext;

/** The Purist: doubles give no pip points, and a band across the middle takes only doubles. */
public final class Purist extends Boss {

  public Purist() {
    super("purist");
  }

  @Override
  public void onTableStart(TableState table) {
    // the middle of the board: 4 x 2 cells
    for (int y = 2; y <= 3; y++) {
      for (int x = 2; x <= 5; x++) {
        Cell cell = table.grid().cell(x, y);
        if (cell.type() != CellType.WALL) {
          cell.setRestriction(Restriction.DOUBLES);
        }
      }
    }
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    ctx.setDoublesScoreZero(true);
  }
}
