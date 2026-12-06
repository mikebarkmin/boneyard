package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** The last play of every table gets x3 Mult. */
public final class LastCall extends HouseRule {

  public LastCall() {
    super("last_call", Rarity.RARE);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (ctx.table().isLastPlay()) {
      ctx.timesMult(this.source(), 3, null);
    }
  }
}
