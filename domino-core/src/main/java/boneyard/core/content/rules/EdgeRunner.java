package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/** Every placed stone on the edge of the grid gives Mult. (tier I to IV: see {@link HouseRule}) */
public final class EdgeRunner extends HouseRule {

  public EdgeRunner() {
    super("edge_runner", Rarity.COMMON);
  }

  private int mult() {
    return this.tiered(4, 8, 13, 20);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      for (Pos p : List.of(s.first(), s.second())) {
        if (p.x() == 0 || p.y() == 0 || p.x() == ctx.grid().width() - 1 || p.y() == ctx.grid().height() - 1) {
          ctx.addMult(this.source(), this.mult(), p);
          break;
        }
      }
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.mult()};
  }
}
