package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/** Every placed stone on the edge of the grid gives +4 Mult. */
public final class EdgeRunner extends HouseRule {

  public EdgeRunner() {
    super("edge_runner", Rarity.COMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      for (Pos p : List.of(s.first(), s.second())) {
        if (p.x() == 0 || p.y() == 0 || p.x() == ctx.grid().width() - 1 || p.y() == ctx.grid().height() - 1) {
          ctx.addMult(this.source(), 4, p);
          break;
        }
      }
    }
  }
}
