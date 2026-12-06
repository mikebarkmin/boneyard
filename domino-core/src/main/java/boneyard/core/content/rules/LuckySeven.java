package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** x2 Mult when the open ends sum to a multiple of 7. */
public final class LuckySeven extends HouseRule {

  public LuckySeven() {
    super("lucky_seven", Rarity.RARE);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    int sum = ctx.grid().endSum();
    if (sum > 0 && sum % 7 == 0) {
      ctx.timesMult(this.source(), 2, null);
    }
  }
}
