package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.CellType;
import boneyard.core.run.TableState;

/** The Gambler scatters dice cells: each rolls a Mult between x0.5 and x3. */
public final class Gambler extends Boss {

  public Gambler() {
    super("gambler");
  }

  @Override
  public void onTableStart(TableState table) {
    table.scatter(CellType.DICE, 5);
  }
}
