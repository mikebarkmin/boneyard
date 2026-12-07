package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.CellType;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.scoring.ScoreContext;

/** The Mason's relic: +3 Mult for every stone of a play that touches a wall or the edge of the grid. */
public final class Trowel extends HouseRule {

  public Trowel() {
    super("trowel", Rarity.RELIC);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      if (touchesWall(ctx, s.first()) || touchesWall(ctx, s.second())) {
        ctx.addMult(this.source(), 3, s.first());
      }
    }
  }

  private static boolean touchesWall(ScoreContext ctx, Pos pos) {
    for (Pos n : pos.neighbours()) {
      if (!ctx.grid().inBounds(n) || ctx.grid().cell(n).type() == CellType.WALL) {
        return true;
      }
    }
    return false;
  }
}
