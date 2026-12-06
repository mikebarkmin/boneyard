package boneyard.core.content;

import boneyard.core.model.CellType;
import boneyard.core.run.TableState;

/**
 * The twist of a normal table, chosen by the player before it starts (one of two offers). Most
 * trade a harder score line for more souls or helpful cells.
 */
public enum TableModifier implements Effect {
  PLAIN(1.0, 0),
  RICH(1.3, 3),
  TIGHT(1.0, 4) {
    @Override
    public int playsDelta() {
      return -1;
    }
  },
  WALLED(1.0, 2) {
    @Override
    public void onTableStart(TableState table) {
      Layouts.overlayWalls(table.grid(), Layouts.PILLARS);
    }
  },
  PAINTED(1.25, 0) {
    @Override
    public void onTableStart(TableState table) {
      table.scatter(CellType.BONUS, 4);
    }
  },
  GOLDEN(1.15, 0) {
    @Override
    public void onTableStart(TableState table) {
      table.scatter(CellType.GOLD, 3);
    }
  },
  GENEROUS(1.2, 0) {
    @Override
    public int knocksDelta() {
      return 2;
    }
  };

  public final double targetFactor;
  public final int rewardBonus;

  TableModifier(double targetFactor, int rewardBonus) {
    this.targetFactor = targetFactor;
    this.rewardBonus = rewardBonus;
  }

  public String id() {
    return this.name().toLowerCase();
  }
}
