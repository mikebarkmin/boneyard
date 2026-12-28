package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.content.Layouts;
import boneyard.core.model.CellType;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;

/** The Mason: a few pillars at the start, then after every play he walls two cells in front of the play. */
public final class Mason extends Boss {

  public Mason() {
    super("mason");
  }

  @Override
  public void onTableStart(TableState table) {
    Layouts.overlayWalls(table.grid(), Layouts.PILLARS);
  }

  @Override
  protected void change(TableState table, Pos p) {
    table.grid().cell(p).setType(CellType.WALL);
  }
}
