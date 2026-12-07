package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.CellType;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;

/**
 * The Hoarder: one stone less in your hand, your gold cells turn into open graves, and after every
 * play two cells in front of the play crack open: a stone laid there is lost after the table.
 */
public final class Hoarder extends Boss {

  public Hoarder() {
    super("hoarder");
  }

  @Override
  public int handSizeDelta() {
    return -1;
  }

  @Override
  public void onTableStart(TableState table) {
    // the run's own cells are already on the grid when bosses set up
    for (Pos p : table.grid().positions()) {
      if (table.grid().cell(p).type() == CellType.GOLD) {
        table.grid().cell(p).setType(CellType.CRACKED);
      }
    }
  }

  @Override
  protected void change(TableState table, Pos p) {
    table.grid().cell(p).setType(CellType.CRACKED);
  }
}
