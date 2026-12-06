package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/** Every placed half showing 6 or more gives +15 points. */
public final class HighRoller extends HouseRule {

  public HighRoller() {
    super("high_roller", Rarity.COMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      for (Pos p : List.of(s.first(), s.second())) {
        if (s.valueAt(p) >= 6) {
          ctx.addPoints(this.source(), 15, p);
        }
      }
    }
  }
}
