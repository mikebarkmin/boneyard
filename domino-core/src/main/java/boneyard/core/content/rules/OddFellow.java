package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/** Every placed half showing an odd number gives points. (tier I to IV: see {@link HouseRule}) */
public final class OddFellow extends HouseRule {

  public OddFellow() {
    super("odd_fellow", Rarity.COMMON);
  }

  private int points() {
    return this.tiered(8, 16, 26, 40);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      for (Pos p : List.of(s.first(), s.second())) {
        if (s.valueAt(p) % 2 == 1) {
          ctx.addPoints(this.source(), this.points(), p);
        }
      }
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.points()};
  }
}
