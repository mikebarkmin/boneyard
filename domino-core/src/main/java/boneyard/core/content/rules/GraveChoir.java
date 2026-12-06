package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** x1.25 Mult for every pattern that scored this play: combos multiply. */
public final class GraveChoir extends HouseRule {

  public GraveChoir() {
    super("grave_choir", Rarity.RARE);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (int i = 0; i < ctx.triggered().size(); i++) {
      ctx.timesMult(this.source(), 1.25, null);
    }
  }
}
