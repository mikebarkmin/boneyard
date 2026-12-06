package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.CellType;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;

/** The Hoarder: one stone less in your hand, and your gold cells turn into cracked cells. */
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
}
