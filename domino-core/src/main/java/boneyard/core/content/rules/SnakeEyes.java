package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/** Every placed half showing 0 or 1 gives +3 Mult. */
public final class SnakeEyes extends HouseRule {

  public SnakeEyes() {
    super("snake_eyes", Rarity.COMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      for (Pos p : List.of(s.first(), s.second())) {
        if (s.valueAt(p) <= 1) {
          ctx.addMult(this.source(), 3, p);
        }
      }
    }
  }
}
