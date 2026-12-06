package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** Every third play of a table gets x2 Mult. */
public final class Clockwork extends HouseRule {

  public Clockwork() {
    super("clockwork", Rarity.UNCOMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (ctx.table().playNumber() % 3 == 0) {
      ctx.timesMult(this.source(), 2, null);
    }
  }
}
