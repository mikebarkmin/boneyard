package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.CellType;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;

/** The Gambler scatters dice cells (each rolls a Mult between x0.5 and x3) and throws two more in front of the play after every play. */
public final class Gambler extends Boss {

  public Gambler() {
    super("gambler");
  }

  @Override
  public void onTableStart(TableState table) {
    table.scatter(CellType.DICE, 5);
  }

  @Override
  protected void change(TableState table, Pos p) {
    table.grid().cell(p).setType(CellType.DICE);
  }
}
