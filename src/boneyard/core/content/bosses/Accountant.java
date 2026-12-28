package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.CellType;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/**
 * The Accountant switches Fives off for the first two plays, lays out minus cells, and after every
 * play taxes the cells in front of the play: two more minus cells.
 */
public final class Accountant extends Boss {

  public Accountant() {
    super("accountant");
  }

  @Override
  public void onTableStart(TableState table) {
    for (int y = 0; y < table.grid().height(); y++) {
      for (int x = 0; x < table.grid().width(); x++) {
        if ((x + y) % 5 == 0 && x % 2 == 0 && table.grid().cell(x, y).type() == CellType.NORMAL) {
          table.grid().cell(x, y).setType(CellType.MINUS);
        }
      }
    }
  }

  @Override
  protected void change(TableState table, Pos p) {
    table.grid().cell(p).setType(CellType.MINUS);
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    if (ctx.table().playNumber() <= 2) {
      ctx.disable(Pattern.FIVES);
    }
  }
}
