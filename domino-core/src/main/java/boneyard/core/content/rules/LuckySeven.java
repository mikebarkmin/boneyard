package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** xMult when the open ends sum to a multiple of 7. (tier I to IV: see {@link HouseRule}) */
public final class LuckySeven extends HouseRule {

  public LuckySeven() {
    super("lucky_seven", Rarity.EPIC);
  }

  private double factor() {
    return this.tiered(2, 2.75, 3.75, 5);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    int sum = ctx.grid().endSum();
    if (sum > 0 && sum % 7 == 0) {
      ctx.timesMult(this.source(), this.factor(), null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.factor()};
  }
}
