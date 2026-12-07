package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/** Every placed half showing 0 or 1 gives Mult. (tier I to IV: see {@link HouseRule}) */
public final class SnakeEyes extends HouseRule {

  public SnakeEyes() {
    super("snake_eyes", Rarity.COMMON);
  }

  private int mult() {
    return this.tiered(3, 6, 10, 15);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      for (Pos p : List.of(s.first(), s.second())) {
        if (s.valueAt(p) <= 1) {
          ctx.addMult(this.source(), this.mult(), p);
        }
      }
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.mult()};
  }
}
