package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/** Every placed stone touching a wall gives Mult. (tier I to IV: see {@link HouseRule}) */
public final class Surveyor extends HouseRule {

  public Surveyor() {
    super("surveyor", Rarity.COMMON);
  }

  private int mult() {
    return this.tiered(4, 8, 13, 20);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      if (touchesWall(ctx, s)) {
        ctx.addMult(this.source(), this.mult(), s.first());
      }
    }
  }

  private static boolean touchesWall(ScoreContext ctx, PlacedStone s) {
    for (Pos p : List.of(s.first(), s.second())) {
      for (Pos n : p.neighbours()) {
        if (ctx.grid().inBounds(n) && ctx.grid().cell(n).isWall()) {
          return true;
        }
      }
    }
    return false;
  }
  @Override
  public Object[] state() {
    return new Object[] {this.mult()};
  }
}
