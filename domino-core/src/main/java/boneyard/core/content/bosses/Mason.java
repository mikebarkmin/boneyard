package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.content.Layouts;
import boneyard.core.run.TableState;

/** The Mason builds walls that cut the grid into narrow corridors. */
public final class Mason extends Boss {

  public Mason() {
    super("mason");
  }

  @Override
  public void onTableStart(TableState table) {
    Layouts.overlayWalls(table.grid(), Layouts.CORRIDORS);
  }
}
